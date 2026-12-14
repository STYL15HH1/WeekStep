package com.weekstep

import android.app.Application

class WeekStepApplication : Application() {
    val container by lazy { AppContainer(this) }
}
