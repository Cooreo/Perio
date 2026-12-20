package com.perio.app

import android.app.Application
import com.perio.app.data.PerioRepository
import com.perio.app.data.update.UpdateManager

class PerioApplication : Application() {
    val repository: PerioRepository by lazy { PerioRepository(applicationContext) }
    val updateManager: UpdateManager by lazy { UpdateManager(applicationContext) }
}
