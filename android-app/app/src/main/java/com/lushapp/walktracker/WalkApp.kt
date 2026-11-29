package com.lushapp.walktracker

import android.app.Application
import com.lushapp.walktracker.data.LegacyMigration
import com.lushapp.walktracker.data.StepStore
import com.lushapp.walktracker.data.WalkRepository

class WalkApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Runs before any activity, service or receiver, so all of them can use
        // the stores straight away.
        StepStore.init(this)
        WalkRepository.init(this)
        LegacyMigration.run(this)
    }
}
