package com.smartplay.pronext

import android.app.Application
import com.smartplay.pronext.bluetooth.SmartPlayManager
import com.smartplay.pronext.data.CarStateRepository

class SmartPlayApp : Application() {
    lateinit var repository: CarStateRepository
        private set
    lateinit var smartPlayManager: SmartPlayManager
        private set

    override fun onCreate() {
        super.onCreate()
        repository = CarStateRepository(this)
        smartPlayManager = SmartPlayManager(this, repository)
    }
}
