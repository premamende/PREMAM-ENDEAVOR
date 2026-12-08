package com.example

import android.content.SharedPreferences
import com.example.data.*
import com.example.security.*
import com.example.update.GitHubReleaseClient
import com.example.update.UpdateCheckOutcome
import com.example.update.VersionComparator
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class SecurityBackupUpdateTest {

    private class InMemoryAesKeyProvider : MasterKeyProvider {
        private val key: SecretKey by lazy {
            KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        }
        override fun getOrCreateKey(): SecretKey = key
    }

    private class InMemorySharedPreferences : SharedPreferences {
        val store = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = store.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = store[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? {
            @Suppress("UNCHECKED_CAST")
            return store[key] as? MutableSet<String> ?: defValues
        }
        override fun getInt(key: String?, defValue: Int): Int = store[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = store[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = store[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = store[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = store.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private var cleared = false

            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
            override fun clear() = apply { cleared = true }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                if (cleared) store.clear()
                pending.forEach { (k, v) ->
                    if (v == null) store.remove(k) else store[k] = v
                }
            }
        }
    }

    @Test
    fun `pin security hashes pin without plaintext and enforces lockout cooldown`() {
        val prefs = InMemorySharedPreferences()
        var fakeClockMs = 1_000_000L
        val manager = PinSecurityManager(prefs, clockMs = { fakeClockMs })

        assertNotNull(PinSecurityManager.validatePinFormat("12"))
        assertNotNull(PinSecurityManager.validatePinFormat("1111"))
        assertNull(PinSecurityManager.validatePinFormat("4829"))

        assertNull(manager.setupPin("4829"))
        assertTrue(manager.hasPinConfigured())

        // Verify PIN is NOT stored in plaintext anywhere in SharedPreferences
        prefs.all.values.forEach { value ->
            assertFalse("PIN must never be stored in plaintext", value.toString().contains("4829"))
        }

        assertEquals(PinVerifyResult.Success, manager.verifyPin("4829"))

        // 5 failed attempts -> 30s lockout
        for (attempt in 1..4) {
            val res = manager.verifyPin("0000")
            assertTrue(res is PinVerifyResult.InvalidPin)
            assertEquals(5 - attempt, (res as PinVerifyResult.InvalidPin).remainingAttempts)
        }
        val fifth = manager.verifyPin("0000")
        assertTrue(fifth is PinVerifyResult.LockedOut)
        assertEquals(30, (fifth as PinVerifyResult.LockedOut).remainingSeconds)

        // Even correct PIN is blocked during cooldown
        assertTrue(manager.verifyPin("4829") is PinVerifyResult.LockedOut)

        // Advance clock past cooldown
        fakeClockMs += 31_000L
        assertEquals(PinVerifyResult.Success, manager.verifyPin("4829"))

        // Change PIN
        assertNotNull(manager.changePin("9999", "7315"))
        assertNull(manager.changePin("4829", "7315"))
        assertEquals(PinVerifyResult.Success, manager.verifyPin("7315"))
    }

    @Test
    fun `aes gcm envelope encrypts decrypts and detects tampering`() {
        val keyProvider = InMemoryAesKeyProvider()
        val key = keyProvider.getOrCreateKey()
        val payload = """{"company":"PREMAM ENDEAVOR","amount":125000}""".toByteArray()

        val c1 = AesGcmEnvelope.encrypt(payload, key)
        val c2 = AesGcmEnvelope.encrypt(payload, key)
        assertFalse("Each encryption must use a fresh random IV", c1.contentEquals(c2))
        assertArrayEquals(payload, AesGcmEnvelope.decrypt(c1, key))

        c1[c1.lastIndex] = (c1[c1.lastIndex].toInt() xor 0xFF).toByte()
        assertThrows(Exception::class.java) {
            AesGcmEnvelope.decrypt(c1, key)
        }
    }

    @Test
    fun `upgrade from v2 plaintext json preserves all user records into encrypted storage`() = runBlocking {
        val tempDir = Files.createTempDirectory("premam_upgrade_test").toFile()
        try {
            val prefs = InMemorySharedPreferences()
            val legacyFile = File(tempDir, LocalStoreRepository.LEGACY_PLAINTEXT_FILE)
            val encryptedFile = File(tempDir, LocalStoreRepository.ENCRYPTED_STORE_FILE)

            val v2Snapshot = AppDatabaseSnapshot(
                schemaVersion = 2,
                lastUpdatedIso = "2026-01-10T10:00:00Z",
                settings = BusinessSettings(companyName = "PREMAM ENDEAVOR PRO", defaultTaxPercent = 18.0),
                clients = listOf(
                    ClientRecord(
                        id = "cl_1",
                        code = "CL-001",
                        businessName = "Apex Trading Co",
                        contactPerson = "R. Verma",
                        phone = "9876543210",
                        email = "accounts@apextrading.in",
                        gstinPan = "27AABCU9603R1ZM",
                        serviceType = "GST & Audit",
                        monthlyRetainer = 15000.0,
                        status = "Retainer",
                        address = "Mumbai"
                    )
                ),
                invoices = listOf(
                    InvoiceRecord(
                        id = "inv_1",
                        invoiceNo = "INV-001",
                        clientId = "cl_1",
                        issueDate = "2026-01-05",
                        dueDate = "2026-01-20",
                        items = listOf(InvoiceItem("Monthly Retainer", 1.0, 15000.0)),
                        taxPercent = 18.0,
                        discount = 0.0,
                        paidAmount = 5000.0,
                        status = "Partial"
                    )
                )
            )

            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            legacyFile.writeText(moshi.adapter(AppDatabaseSnapshot::class.java).toJson(v2Snapshot))
            prefs.edit().putBoolean(LocalStoreRepository.KEY_CLEAN_V2_MIGRATED, true).commit()

            val repo = LocalStoreRepository(tempDir, prefs, InMemoryAesKeyProvider())
            val loaded = repo.loadSnapshot()

            assertEquals(LocalStoreRepository.CURRENT_SCHEMA_VERSION, loaded.schemaVersion)
            assertEquals(1, loaded.clients.size)
            assertEquals("Apex Trading Co", loaded.clients.first().businessName)
            assertEquals(1, loaded.invoices.size)
            assertEquals("PREMAM ENDEAVOR PRO", loaded.settings.companyName)
            assertTrue("Encrypted file must be created on upgrade", encryptedFile.exists())
            assertFalse("Legacy plaintext JSON must be deleted after migration", legacyFile.exists())

            val reloaded = repo.loadSnapshot()
            assertEquals(1, reloaded.clients.size)
            assertEquals(12700.0, reloaded.invoices.first().balanceDue, 0.01)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `encrypted backup export and restore validates passphrase and integrity`() {
        val tempDir = Files.createTempDirectory("premam_backup_test").toFile()
        try {
            val repo = LocalStoreRepository(tempDir, InMemorySharedPreferences(), InMemoryAesKeyProvider())
            val original = repo.createEmptySnapshot().copy(
                clients = listOf(
                    ClientRecord(
                        id = "cl_99",
                        code = "CL-099",
                        businessName = "Horizon Infra Ltd",
                        contactPerson = "S. Nair",
                        phone = "9820012345",
                        email = "finance@horizon.com",
                        gstinPan = "27AAACH1234A1Z5",
                        serviceType = "MIS",
                        monthlyRetainer = 25000.0,
                        status = "Active",
                        address = "Pune"
                    )
                )
            )

            val backupBytes = repo.exportEncryptedBackup(original, "StrongVault#2026")
            assertEquals("PMBK1", String(backupBytes.copyOfRange(0, 5)))
            assertFalse(String(backupBytes).contains("Horizon Infra Ltd"))

            assertThrows(BackupCryptoException::class.java) {
                repo.decryptEncryptedBackup(backupBytes, "WrongPassphrase")
            }

            val restored = repo.decryptEncryptedBackup(backupBytes, "StrongVault#2026")
            assertEquals(1, restored.clients.size)
            assertEquals("Horizon Infra Ltd", restored.clients.first().businessName)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `version comparator and github release parser evaluate updates safely`() {
        assertTrue(VersionComparator.isNewerVersion("1.0", "v1.1.0"))
        assertTrue(VersionComparator.isNewerVersion("1.0.2", "1.0.10"))
        assertFalse(VersionComparator.isNewerVersion("1.2.0", "v1.2.0"))
        assertFalse(VersionComparator.isNewerVersion("2.0", "v1.9.9"))

        val releaseJson = """
            {
              "tag_name": "v1.2.0",
              "name": "Premam Endeavor BMS v1.2.0",
              "body": "- Added AES-GCM local storage encryption\n- Added PIN & biometric lock",
              "html_url": "https://github.com/premam-endeavor/bms/releases/tag/v1.2.0",
              "published_at": "2026-12-01T10:15:00Z",
              "prerelease": false,
              "draft": false,
              "assets": [
                {
                  "name": "premam-bms-v1.2.0.apk",
                  "browser_download_url": "https://github.com/premam-endeavor/bms/releases/download/v1.2.0/premam-bms-v1.2.0.apk",
                  "size": 8421000
                }
              ]
            }
        """.trimIndent()

        val outcome = GitHubReleaseClient.parseAndEvaluateReleaseJson(releaseJson, "1.0")
        assertTrue(outcome is UpdateCheckOutcome.Available)
        val info = (outcome as UpdateCheckOutcome.Available).info
        assertEquals("1.2.0", info.latestVersion)
        assertEquals("2026-12-01", info.publishedDate)
        assertTrue(info.downloadUrl.endsWith(".apk"))

        assertTrue(GitHubReleaseClient.isAllowedGitHubUrl("https://github.com/owner/repo/releases/tag/v1.0"))
        assertFalse(GitHubReleaseClient.isAllowedGitHubUrl("http://github.com/owner/repo/releases"))
        assertFalse(GitHubReleaseClient.isAllowedGitHubUrl("https://evil.example.com/fake.apk"))
    }

    @Test
    fun `input validators reject malformed dates emails phones and github slugs`() {
        assertTrue(InputValidators.isValidIsoDate("2026-12-08"))
        assertFalse(InputValidators.isValidIsoDate("08/12/2026"))
        assertTrue(InputValidators.isValidMonth("2026-09"))
        assertFalse(InputValidators.isValidMonth("2026-13"))
        assertTrue(InputValidators.isValidOptionalEmail("accounts@company.co.in"))
        assertFalse(InputValidators.isValidOptionalEmail("not-an-email"))
        assertTrue(InputValidators.isValidOptionalGithubRepo("premam-org/bms-android"))
        assertFalse(InputValidators.isValidOptionalGithubRepo("https://github.com/premam-org/bms"))
        assertTrue(InputValidators.isValidPositiveNumber("120.5"))
        assertFalse(InputValidators.isValidPositiveNumber("0"))
        assertFalse(InputValidators.isValidPositiveNumber("-10"))
    }
}
