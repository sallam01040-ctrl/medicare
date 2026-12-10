package com.medicare.android

import android.app.Application
import com.medicare.android.data.local.SessionPreferences
import com.medicare.android.data.remote.NetworkClient
import com.medicare.android.data.repository.MedicareRepository

class MedicareApp : Application() {
    lateinit var sessionPreferences: SessionPreferences
        private set
    lateinit var networkClient: NetworkClient
        private set
    lateinit var repository: MedicareRepository
        private set

    override fun onCreate() {
        super.onCreate()
        sessionPreferences = SessionPreferences(this)
        networkClient = NetworkClient(sessionPreferences)
        repository = MedicareRepository(sessionPreferences, networkClient)
    }
}
