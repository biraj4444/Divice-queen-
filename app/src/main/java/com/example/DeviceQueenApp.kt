package com.example

import android.app.Application
import com.example.data.ai.AiCharacterRepository
import com.example.data.ai.FirebaseAiCharacterRepository
import com.example.data.db.BuiltInCatalog
import com.example.data.db.DeviceQueenDatabase
import com.example.data.prefs.LiveSettingsDataStore
import com.example.engine.MediaStickerProcessor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DeviceQueenApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: DeviceQueenDatabase
        private set

    lateinit var settingsStore: LiveSettingsDataStore
        private set

    lateinit var mediaProcessor: MediaStickerProcessor
        private set

    lateinit var aiRepository: AiCharacterRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = DeviceQueenDatabase.getInstance(this)
        settingsStore = LiveSettingsDataStore(this)
        mediaProcessor = MediaStickerProcessor(this)
        aiRepository = FirebaseAiCharacterRepository()

        appScope.launch {
            database.characterDao().insertMissing(BuiltInCatalog.defaultCharacters)
        }
    }
}
