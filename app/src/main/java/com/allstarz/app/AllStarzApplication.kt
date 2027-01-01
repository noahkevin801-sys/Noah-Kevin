package com.allstarz.app

import android.app.Application
import com.allstarz.app.core.network.FirebaseRtdbRepository
import com.allstarz.app.core.worker.IndustrySimulationWorker

class AllStarzApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseRtdbRepository.initializeIfAvailable(this)
        IndustrySimulationWorker.schedule(this)
    }
}
