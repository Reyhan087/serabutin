package com.aibot.serabutin

import android.app.Application
import com.aibot.serabutin.di.AppContainer

/**
 * Kelas Application, sudah didaftarkan di AndroidManifest.xml:
 *   <application android:name=".SerabutinApp" ...>
 */
class SerabutinApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContainer.init(this)
    }
}
