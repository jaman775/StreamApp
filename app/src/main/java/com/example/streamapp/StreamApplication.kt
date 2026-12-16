package com.example.streamapp

import android.app.Application
import com.example.streamapp.applog.AppLog

class StreamApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLog.init(this) // সবার আগে: ক্র্যাশ হ্যান্ডলার ও লগার চালু
    }
}
