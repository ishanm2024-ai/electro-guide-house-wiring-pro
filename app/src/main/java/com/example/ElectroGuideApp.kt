package com.example

import android.app.Application
import com.example.data.local.ElectroDatabase
import com.example.data.local.SettingsStore
import com.example.data.remote.CloudSyncRepository
import com.example.data.repository.ElectroRepository
import com.google.firebase.firestore.FirebaseFirestore

class ElectroGuideApp : Application() {
    val database: ElectroDatabase by lazy { ElectroDatabase.getDatabase(this) }
    val repository: ElectroRepository by lazy { ElectroRepository(database) }
    val settingsStore: SettingsStore by lazy { SettingsStore(this) }
    val cloudSyncRepository: CloudSyncRepository by lazy {
        val dbId = getString(R.string.firestore_database_id)
        CloudSyncRepository(FirebaseFirestore.getInstance(dbId))
    }
}
