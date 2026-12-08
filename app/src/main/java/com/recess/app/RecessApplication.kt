package com.recess.app

import android.app.Application

class RecessApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
