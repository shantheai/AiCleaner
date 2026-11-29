package com.example

import android.app.Application
import androidx.work.Configuration

/**
 * Application entry point configuring a dedicated WorkManager JobScheduler ID range
 * (10000..20000) so scheduled background workers never collide with StorageMonitorJobService (7401).
 */
class AiCleanerApplication : Application(), Configuration.Provider {

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setJobSchedulerJobIdRange(10_000, 20_000)
            .build()
}
