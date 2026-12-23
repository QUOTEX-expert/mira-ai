package com.mira.companion.data

import android.app.Application
import androidx.room.Room

class MiraApplication : Application() {
    val database: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "mira-private.db").build()
    }

    val repository: MiraRepository by lazy { MiraRepository(database.miraDao()) }
    val settings: MiraSettings by lazy { MiraSettings(this) }
    val keyStore: SecureKeyStore by lazy { SecureKeyStore(this) }
}
