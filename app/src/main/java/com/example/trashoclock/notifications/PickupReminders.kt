package com.example.trashoclock.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.trashoclock.MainActivity
import com.example.trashoclock.R
import com.example.trashoclock.data.AppPreferences
import com.example.trashoclock.data.UiText
import com.example.trashoclock.data.realMessage
import com.example.trashoclock.data.uiText
import com.example.trashoclock.ui.home.PickUpSchedule
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * The evening-before reminder: "Garbage collection tomorrow at 11:30 AM. Prepare your trash!"
 *
 * WorkManager runs one job at [REMINDER_TIME] the day before the next pickup. That job
 * re-reads the user's barangay schedule (it may have changed), posts the notification,
 * and schedules the next one, so the chain keeps going (it also survives reboots).
 */
object PickupReminders {
    private const val TAG = "PickupReminders"
    private const val CHANNEL_ID = "pickup_reminders"
    private const val WORK_NAME = "pickup-reminder"
    private const val NOTIFICATION_ID = 1001

    /** When the reminder fires: 7:00 PM the evening before pickup. */
    val REMINDER_TIME: LocalTime = LocalTime.of(19, 0)

    /** The next reminder moment after [now], or null if the schedule has no days. */
    fun nextReminderAt(schedule: PickUpSchedule, now: LocalDateTime): LocalDateTime? =
        (0L..8L).asSequence()
            .map { now.toLocalDate().plusDays(it) }
            .filter { it.dayOfWeek in schedule.days }
            .map { it.minusDays(1).atTime(REMINDER_TIME) }
            .firstOrNull { it.isAfter(now) }

    /** Reads the user's schedule, then schedules the next reminder. [onResult] gets null on success. */
    fun schedule(context: Context, onResult: (UiText?) -> Unit = {}) {
        val app = context.applicationContext
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return onResult(uiText(R.string.error_not_logged_in))
        val db = FirebaseFirestore.getInstance()
        db.collection("Users").document(uid).get()
            .continueWithTask { task ->
                val barangayId = task.result.getString("BarangayID").orEmpty()
                require(barangayId.isNotBlank()) { "Users/$uid has no BarangayID" }
                db.collection("Schedules").document(barangayId).get()
            }
            .addOnSuccessListener { doc ->
                val schedule = doc.toSchedule()
                val next = schedule?.let { nextReminderAt(it, LocalDateTime.now()) }
                if (next == null) {
                    Log.e(TAG, "No pickup days in Schedules/${doc.id}; nothing to schedule")
                    onResult(uiText(R.string.error_no_schedule))
                } else {
                    enqueue(app, next, ExistingWorkPolicy.REPLACE)
                    onResult(null)
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Couldn't read the schedule for reminders", e)
                onResult(uiText(R.string.error_schedule_reminders, e.realMessage()))
            }
    }

    /** Re-plans the reminders if the switch is on, e.g. after the barangay changed or at app start. */
    fun refreshIfEnabled(context: Context) {
        val app = context.applicationContext
        CoroutineScope(Dispatchers.Main).launch {
            if (AppPreferences.get(app).notificationsEnabled.first()) schedule(app)
        }
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    internal fun enqueue(context: Context, at: LocalDateTime, policy: ExistingWorkPolicy) {
        val delay = Duration.between(LocalDateTime.now(), at).toMillis().coerceAtLeast(0)
        Log.i(TAG, "Next pickup reminder at $at")
        val request = OneTimeWorkRequestBuilder<PickupReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }

    internal fun DocumentSnapshot.toSchedule(): PickUpSchedule? {
        if (!exists()) return null
        val days = (get("Days") as? List<*>).orEmpty().filterIsInstance<String>()
        return PickUpSchedule.fromFirestore(days, getString("Time").orEmpty())
    }

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.notification_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    internal fun show(context: Context, time: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e(TAG, "POST_NOTIFICATIONS isn't granted; skipping the reminder")
            return
        }
        createChannel(context)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = if (time.isBlank()) context.getString(R.string.reminder_text_no_time)
        else context.getString(R.string.reminder_text, time)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}

/** Runs the evening before a pickup: shows the reminder, then schedules the next one. */
class PickupReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success() // logged out: stop
        return try {
            val db = FirebaseFirestore.getInstance()
            val user = Tasks.await(db.collection("Users").document(uid).get(), 30, TimeUnit.SECONDS)
            val barangayId = user.getString("BarangayID").orEmpty()
            val schedule = with(PickupReminders) {
                Tasks.await(db.collection("Schedules").document(barangayId).get(), 30, TimeUnit.SECONDS).toSchedule()
            } ?: return Result.success()

            // WorkManager can run late; only remind if tomorrow really is a pickup day
            if (LocalDate.now().plusDays(1).dayOfWeek in schedule.days) {
                PickupReminders.show(applicationContext, schedule.timeLabel)
            }
            // Plan from a minute from now, so this evening's slot isn't picked again
            PickupReminders.nextReminderAt(schedule, LocalDateTime.now().plusMinutes(1))?.let {
                // Runs after this job finishes, instead of cancelling it
                PickupReminders.enqueue(applicationContext, it, ExistingWorkPolicy.APPEND_OR_REPLACE)
            }
            Result.success()
        } catch (e: Exception) {
            Log.e("PickupReminders", "Reminder job failed; WorkManager will retry", e)
            Result.retry()
        }
    }
}
