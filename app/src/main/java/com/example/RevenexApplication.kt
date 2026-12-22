package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.data.local.StudentProfileStore
import com.example.data.local.TeacherProfileStore
import com.example.data.push.PushRegistrar

class RevenexApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    com.example.ui.theme.AppearanceSystemBars.install(this)
    StudentProfileStore.init(this)
    TeacherProfileStore.init(this)
    PushRegistrar.init(this)
    if (Build.VERSION.SDK_INT >= 26) {
      val manager = getSystemService(NotificationManager::class.java)
      if (manager.getNotificationChannel(PushRegistrar.CHANNEL_ID) == null) {
        manager.createNotificationChannel(
          NotificationChannel(PushRegistrar.CHANNEL_ID, "School alerts", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Notices, approvals and fee reminders from your school"
          },
        )
      }
    }
  }
}
