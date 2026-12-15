package com.example.payreminder

import android.app.Application

class PayReminderApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
