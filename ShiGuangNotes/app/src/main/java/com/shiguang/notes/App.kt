package com.shiguang.notes

import android.app.Application
import com.shiguang.notes.data.AppDatabase

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        AppDatabase.get(this)  // 预热数据库
    }
}
