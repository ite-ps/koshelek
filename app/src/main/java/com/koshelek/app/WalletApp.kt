package com.koshelek.app

import android.app.Application
import com.koshelek.app.data.WalletRepository
import com.koshelek.app.widget.WidgetUpdater

class WalletApp : Application() {

    lateinit var repository: WalletRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = WalletRepository(filesDir) { data ->
            WidgetUpdater.updateAll(this, data)
        }
    }
}
