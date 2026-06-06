package com.XiaoBaiAccount.mobile

import android.app.Application
import com.XiaoBaiAccount.mobile.security.AppHardening

class MySSOApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppHardening.enforce(this)
    }
}
