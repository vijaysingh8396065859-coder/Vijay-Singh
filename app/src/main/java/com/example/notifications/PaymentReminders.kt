package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DairyFormatters
import java.util.Calendar

/**
 * v3.3: Payment dialog ke "रिमाइंडर सेट करें" switch ke liye one-shot reminder.
 * Switch ON karke payment save karne par agli shaam 6:00 baje (aaj 6 baje se
 * pehle ho to aaj hi, warna kal) ek local notification aata hai jo USER ko
 * yaad dilata hai ki is grahak ko payment reminder bhejna hai.
 * Koi Firestore write nahi, koi auto-WhatsApp nahi — sirf local alarm.
 * Alarm inexact hai (setAndAllowWhileIdle) taaki exact-alarm permission ki
 * zaroorat na pade; kuch minute ka farak reminder ke liye chalega.
 */
object PaymentReminders {
    const val CHANNEL_ID = "payment_reminders"
    const val REMINDER_HOUR = 18
    const val REMINDER_MINUTE = 0
    internal const val REQUEST_BASE = 5000

    fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Payment Reminder",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Grahak ko payment yaad dilane ka reminder"
        }
        manager.createNotificationChannel(channel)
    }

    fun schedule(context: Context, customerName: String, amount: Double) {
        createChannel(context)
        val requestCode = REQUEST_BASE + (customerName.hashCode() and 0x3FFF)
        val intent = Intent(context, PaymentReminderReceiver::class.java)
            .putExtra(PaymentReminderReceiver.EXTRA_CUSTOMER_NAME, customerName)
            .putExtra(PaymentReminderReceiver.EXTRA_AMOUNT, amount)
            .putExtra(PaymentReminderReceiver.EXTRA_REQUEST_CODE, requestCode)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, REMINDER_HOUR)
            set(Calendar.MINUTE, REMINDER_MINUTE)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                next.timeInMillis,
                pendingIntent
            )
        } catch (e: SecurityException) {
            // Alarm permission na mile to bhi payment save par koi asar nahi
        }
    }
}

class PaymentReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val customerName = intent.getStringExtra(EXTRA_CUSTOMER_NAME) ?: "ग्राहक"
        val amount = intent.getDoubleExtra(EXTRA_AMOUNT, 0.0)
        val requestCode = intent.getIntExtra(EXTRA_REQUEST_CODE, PaymentReminders.REQUEST_BASE)

        PaymentReminders.createChannel(context)

        val title = "💰 Payment reminder bhejo"
        val text = if (amount > 0.0) {
            "$customerName ko payment reminder bhejo — राशि " +
                DairyFormatters.formatRupees(DairyFormatters.roundToRupee(amount)) + "।"
        } else {
            "$customerName ko payment reminder bhejo।"
        }

        val openIntent = PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, PaymentReminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_drop)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(requestCode, notification)
        } catch (e: SecurityException) {
            // Notification permission nahi mili — chup chaap aage badho
        }
    }

    companion object {
        const val EXTRA_CUSTOMER_NAME = "extra_customer_name"
        const val EXTRA_AMOUNT = "extra_amount"
        const val EXTRA_REQUEST_CODE = "extra_request_code"
    }
}
