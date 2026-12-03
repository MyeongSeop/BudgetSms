package app.budgetbook.sms

import android.app.job.JobParameters
import android.app.job.JobService
import kotlin.concurrent.thread

class SendJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        thread { jobFinished(params, !Outbox.flush(this)) }
        return true
    }

    override fun onStopJob(params: JobParameters) = true // stopped mid-send: retry later, server dedupes repeats
}
