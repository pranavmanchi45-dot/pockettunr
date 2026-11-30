package com.pockettunr.app

import android.app.Application
import android.content.Context
import com.pockettunr.app.data.Downloads
import com.pockettunr.app.data.Library
import com.pockettunr.app.data.Prefs

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        ctx = applicationContext
        Prefs.init(this)
        Library.init(this)
        Downloads.init(this)
    }

    companion object {
        lateinit var ctx: Context
    }
}
