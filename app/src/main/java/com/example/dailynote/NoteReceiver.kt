package com.example.dailynote

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import java.io.File
import java.util.Calendar

class NoteReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("dailynote", Context.MODE_PRIVATE)
        val notesRaw = prefs.getString("notes", "") ?: ""

        val notes = notesRaw.split(Regex("\\n\\s*\\n"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (notes.isEmpty()) return

        var index = prefs.getInt("index", 0)
        if (index >= notes.size) index = 0
        val note = notes[index]
        prefs.edit().putInt("index", index + 1).apply()

        val senderName = "Doran"

        val displayIntent = Intent(context, NoteDisplayActivity::class.java).apply {
            putExtra("note", note)
            putExtra("sender", senderName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, displayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = "dailynote_channel"
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, "Daily Note", NotificationManager.IMPORTANCE_HIGH
            )
            nm.createNotificationChannel(channel)
        }

        val avatarFile = File(context.filesDir, "avatar.png")
        val largeIcon = if (avatarFile.exists()) {
            BitmapFactory.decodeFile(avatarFile.absolutePath)
        } else null

        val lines = note.split("\n")
        val preview = if (lines.size >= 2) "${lines[0]}\n${lines[1]}" else note

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setLargeIcon(largeIcon)
            .setContentTitle(senderName)
            .setContentText(preview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        // Chống trùng lặp: ID theo ngày trong năm
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        nm.notify(dayOfYear, notification)

        // Đặt lịch cho ngày mai
        MainActivity.scheduleDailyAlarm(context)
    }
}
