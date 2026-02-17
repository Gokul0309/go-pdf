package com.gopdf.app

import android.app.Application

class GoPdfApplication : Application() {

    lateinit var database: com.gopdf.app.data.database.GoPdfDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = com.gopdf.app.data.database.GoPdfDatabase.getInstance(this)
    }

    companion object {
        lateinit var instance: GoPdfApplication
            private set
    }
}
