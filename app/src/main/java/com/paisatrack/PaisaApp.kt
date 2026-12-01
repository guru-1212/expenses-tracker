package com.paisatrack

import android.app.Application
import com.paisatrack.data.AppDatabase
import com.paisatrack.data.Prefs
import com.paisatrack.data.Repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class PaisaApp : Application() {
    /** For work that must finish even when no screen is open (new SMS). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val repository: Repository by lazy { Repository(AppDatabase.get(this)) }
    val prefs: Prefs by lazy { Prefs(this) }
}
