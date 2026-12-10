package com.countrycodemodule

import android.app.Application
import com.vr.countrycode.util.CountryUtils

class DemoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CountryUtils.preload(this)
    }
}
