package com.example.workouter6

import android.app.Application
// הסרנו את הייבוא של AndroidThreeTen

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // AndroidThreeTen.init(this) // הסרנו את השורה הזו
    }
}