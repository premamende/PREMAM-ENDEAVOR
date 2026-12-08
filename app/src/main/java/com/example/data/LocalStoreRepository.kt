package com.example.data

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LocalStoreRepository(context: Context) {

    private val storageFile = File(context.filesDir, "premam_endeavor_bms_local_store.json")

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(AppDatabaseSnapshot::class.java).indent("  ")

    suspend fun loadSnapshot(): AppDatabaseSnapshot = withContext(Dispatchers.IO) {
        if (!storageFile.exists()) {
            val seed = DemoDataSeed.createSeed()
            saveSnapshotInternal(seed)
            return@withContext seed
        }
        return@withContext try {
            val json = storageFile.readText()
            adapter.fromJson(json) ?: DemoDataSeed.createSeed().also { saveSnapshotInternal(it) }
        } catch (_: Exception) {
            DemoDataSeed.createSeed().also { saveSnapshotInternal(it) }
        }
    }

    suspend fun saveSnapshot(snapshot: AppDatabaseSnapshot) = withContext(Dispatchers.IO) {
        saveSnapshotInternal(snapshot)
    }

    fun exportJsonString(snapshot: AppDatabaseSnapshot): String {
        return adapter.toJson(snapshot)
    }

    private fun saveSnapshotInternal(snapshot: AppDatabaseSnapshot) {
        val json = adapter.toJson(snapshot)
        storageFile.writeText(json)
    }
}
