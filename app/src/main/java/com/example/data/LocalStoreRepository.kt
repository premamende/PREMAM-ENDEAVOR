package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.security.AesGcmEnvelope
import com.example.security.AndroidKeystoreMasterKeyProvider
import com.example.security.BackupCrypto
import com.example.security.BackupCryptoException
import com.example.security.MasterKeyProvider
import com.example.ui.Formatters
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LocalStoreRepository(
    filesDir: File,
    private val prefs: SharedPreferences,
    private val masterKeyProvider: MasterKeyProvider = AndroidKeystoreMasterKeyProvider()
) {
    constructor(
        context: Context,
        masterKeyProvider: MasterKeyProvider = AndroidKeystoreMasterKeyProvider()
    ) : this(
        filesDir = context.filesDir,
        prefs = context.getSharedPreferences("premam_bms_prefs", Context.MODE_PRIVATE),
        masterKeyProvider = masterKeyProvider
    )

    private val encryptedFile = File(filesDir, ENCRYPTED_STORE_FILE)
    private val tempEncryptedFile = File(filesDir, "$ENCRYPTED_STORE_FILE.tmp")
    private val legacyPlaintextFile = File(filesDir, LEGACY_PLAINTEXT_FILE)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(AppDatabaseSnapshot::class.java).indent("  ")

    fun createEmptySnapshot(preserveSettings: BusinessSettings? = null): AppDatabaseSnapshot {
        return AppDatabaseSnapshot(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            lastUpdatedIso = Formatters.nowIso(),
            settings = preserveSettings ?: BusinessSettings(
                activeMonth = Formatters.currentMonthIso(),
                activeFiscalYear = Formatters.currentFiscalYear()
            )
        )
    }

    suspend fun loadSnapshot(): AppDatabaseSnapshot = withContext(Dispatchers.IO) {
        val cleanMigrated = prefs.getBoolean(KEY_CLEAN_V2_MIGRATED, false)

        // 1. Primary path: encrypted AES-GCM store exists
        if (encryptedFile.exists()) {
            return@withContext try {
                val encryptedBytes = encryptedFile.readBytes()
                val key = masterKeyProvider.getOrCreateKey()
                val json = AesGcmEnvelope.decrypt(encryptedBytes, key).toString(Charsets.UTF_8)
                val parsed = adapter.fromJson(json)
                if (parsed == null || parsed.schemaVersion < MIN_PRESERVED_SCHEMA_VERSION) {
                    val clean = createEmptySnapshot()
                    saveSnapshotInternal(clean)
                    clean
                } else if (parsed.schemaVersion < CURRENT_SCHEMA_VERSION) {
                    val upgraded = parsed.copy(
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                        lastUpdatedIso = Formatters.nowIso()
                    )
                    saveSnapshotInternal(upgraded)
                    upgraded
                } else {
                    parsed
                }
            } catch (_: Exception) {
                val clean = createEmptySnapshot()
                saveSnapshotInternal(clean)
                clean
            }
        }

        // 2. Upgrade path: migrate v2 plaintext JSON into AES-GCM encrypted store WITHOUT losing user records
        if (legacyPlaintextFile.exists()) {
            val migrated = try {
                val legacyJson = legacyPlaintextFile.readText()
                val parsed = adapter.fromJson(legacyJson)
                if (parsed != null && (cleanMigrated || parsed.schemaVersion >= MIN_PRESERVED_SCHEMA_VERSION)) {
                    parsed.copy(
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                        lastUpdatedIso = Formatters.nowIso()
                    )
                } else {
                    createEmptySnapshot()
                }
            } catch (_: Exception) {
                createEmptySnapshot()
            }

            saveSnapshotInternal(migrated)
            legacyPlaintextFile.delete()
            prefs.edit().putBoolean(KEY_CLEAN_V2_MIGRATED, true).apply()
            return@withContext migrated
        }

        // 3. Fresh install
        val empty = createEmptySnapshot()
        saveSnapshotInternal(empty)
        prefs.edit().putBoolean(KEY_CLEAN_V2_MIGRATED, true).apply()
        return@withContext empty
    }

    suspend fun saveSnapshot(snapshot: AppDatabaseSnapshot) = withContext(Dispatchers.IO) {
        saveSnapshotInternal(snapshot.copy(schemaVersion = CURRENT_SCHEMA_VERSION))
    }

    suspend fun clearStorageFile(preserveSettings: BusinessSettings): AppDatabaseSnapshot = withContext(Dispatchers.IO) {
        if (encryptedFile.exists()) {
            encryptedFile.delete()
        }
        if (legacyPlaintextFile.exists()) {
            legacyPlaintextFile.delete()
        }
        val clean = createEmptySnapshot(preserveSettings)
        saveSnapshotInternal(clean)
        clean
    }

    fun exportJsonString(snapshot: AppDatabaseSnapshot): String {
        return adapter.toJson(snapshot)
    }

    fun exportEncryptedBackup(snapshot: AppDatabaseSnapshot, passphrase: String): ByteArray {
        val jsonBytes = adapter.toJson(snapshot.copy(schemaVersion = CURRENT_SCHEMA_VERSION))
            .toByteArray(Charsets.UTF_8)
        return BackupCrypto.encryptBackup(jsonBytes, passphrase)
    }

    fun decryptEncryptedBackup(encryptedBytes: ByteArray, passphrase: String): AppDatabaseSnapshot {
        val plaintextBytes = BackupCrypto.decryptBackup(encryptedBytes, passphrase)
        val parsed = try {
            adapter.fromJson(plaintextBytes.toString(Charsets.UTF_8))
        } catch (ex: Exception) {
            throw BackupCryptoException("Decrypted backup data is invalid or corrupted.", ex)
        } ?: throw BackupCryptoException("Backup archive contained no valid records.")

        if (parsed.schemaVersion < MIN_PRESERVED_SCHEMA_VERSION) {
            throw BackupCryptoException("Unsupported backup schema version (${parsed.schemaVersion}).")
        }
        return parsed.copy(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            lastUpdatedIso = Formatters.nowIso()
        )
    }

    private fun saveSnapshotInternal(snapshot: AppDatabaseSnapshot) {
        val jsonBytes = adapter.toJson(snapshot).toByteArray(Charsets.UTF_8)
        val key = masterKeyProvider.getOrCreateKey()
        val encrypted = AesGcmEnvelope.encrypt(jsonBytes, key)
        tempEncryptedFile.writeBytes(encrypted)
        if (encryptedFile.exists()) {
            encryptedFile.delete()
        }
        if (!tempEncryptedFile.renameTo(encryptedFile)) {
            encryptedFile.writeBytes(encrypted)
            tempEncryptedFile.delete()
        }
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 3
        const val MIN_PRESERVED_SCHEMA_VERSION = 2
        const val ENCRYPTED_STORE_FILE = "premam_endeavor_bms_local_store.enc"
        const val LEGACY_PLAINTEXT_FILE = "premam_endeavor_bms_local_store.json"
        const val KEY_CLEAN_V2_MIGRATED = "clean_storage_v2_migrated"
    }
}
