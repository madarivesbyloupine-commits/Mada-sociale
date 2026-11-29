package com.example

import android.app.Application
import com.example.data.local.MadaDatabase
import com.example.data.local.ThemePreferences
import com.example.data.remote.SupabaseClientFactory
import com.example.data.repository.MadaSocialRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MadaSocialApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: MadaDatabase
        private set

    lateinit var repository: MadaSocialRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = MadaDatabase.getInstance(this)
        val prefs = ThemePreferences(this)
        val supabase = SupabaseClientFactory.create()
        repository = MadaSocialRepository(
            context = this,
            dao = database.madaDao(),
            prefs = prefs,
            supabase = supabase
        )

        appScope.launch {
            MadaDatabase.seedCommunityDirectoryIfEmpty(this@MadaSocialApplication, database)
        }
    }
}
