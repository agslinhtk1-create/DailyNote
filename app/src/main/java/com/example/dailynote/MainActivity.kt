package com.example.dailynote

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var editText: EditText
    private lateinit var timePicker: TimePicker
    private lateinit var avatarPreview: ImageView
    private lateinit var textNext: TextView
    private val pickNoteFileRequest = 100
    private val pickAvatarRequest = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        editText = findViewById(R.id.editTextNotes)
        timePicker = findViewById(R.id.timePicker)
        avatarPreview = findViewById(R.id.avatarPreview)
        textNext = findViewById(R.id.textNext)
        val buttonSave = findViewById<Button>(R.id.buttonSave)
        val buttonImport = findViewById<Button>(R.id.buttonImport)
        val buttonPickAvatar = findViewById<Button>(R.id.buttonPickAvatar)
        val buttonTest = findViewById<Button>(R.id.buttonTest)
        val buttonReset = findViewById<Button>(R.id.buttonReset)
        val buttonIconDefault = findViewById<Button>(R.id.buttonIconDefault)
        val buttonIconCustom = findViewById<Button>(R.id.buttonIconCustom)

        val prefs = getSharedPreferences("dailynote", Context.MODE_PRIVATE)
        editText.setText(prefs.getString("notes", ""))
        timePicker.hour = prefs.getInt("hour", 22)
        timePicker.minute = prefs.getInt("minute", 0)

        loadAvatarPreview()
        updateNextPreview()

        buttonSave.setOnClickListener {
            prefs.edit()
                .putString("notes", editText.text.toString())
                .putInt("hour", timePicker.hour)
                .putInt("minute", timePicker.minute)
                .apply()
            scheduleDailyAlarm(this)
            updateNextPreview()
            Toast.makeText(
                this,
                "Đã lưu, gửi lúc ${timePicker.hour}:${String.format("%02d", timePicker.minute)} hàng ngày",
                Toast.LENGTH_SHORT
            ).show()
        }

        buttonImport.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "text/*"
            }
            startActivityForResult(intent, pickNoteFileRequest)
        }

        buttonPickAvatar.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
            }
            startActivityForResult(intent, pickAvatarRequest)
        }

        buttonTest.setOnClickListener {
            val intent = Intent(this, NoteReceiver::class.java)
            sendBroadcast(intent)
            Toast.makeText(this, "Đã gửi thử", Toast.LENGTH_SHORT).show()
        }

        buttonReset.setOnClickListener {
            prefs.edit().putInt("index", 0).apply()
            updateNextPreview()
            Toast.makeText(this, "Đã đặt lại về tin đầu", Toast.LENGTH_SHORT).show()
        }

        buttonIconDefault.setOnClickListener { switchIcon(false) }
        buttonIconCustom.setOnClickListener { switchIcon(true) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    private fun switchIcon(useCustom: Boolean) {
        val pm = packageManager
        val default = ComponentName(this, "com.example.dailynote.MainActivity")
        val custom = ComponentName(this, "com.example.dailynote.MainActivityCustom")

        if (useCustom) {
            pm.setComponentEnabledSetting(default, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            pm.setComponentEnabledSetting(custom, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        } else {
            pm.setComponentEnabledSetting(custom, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            pm.setComponentEnabledSetting(default, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        }
        Toast.makeText(this, "Đã đổi icon, chờ launcher cập nhật", Toast.LENGTH_SHORT).show()
    }

    private fun loadAvatarPreview() {
        val file = File(filesDir, "avatar.png")
        if (file.exists()) {
            avatarPreview.setImageBitmap(BitmapFactory.decodeFile(file.absolutePath))
        }
    }

    private fun updateNextPreview() {
        val prefs = getSharedPreferences("dailynote", Context.MODE_PRIVATE)
        val index = prefs.getInt("index", 0)
        val notes = editText.text.toString()
            .split(Regex("\\n\\s*\\n"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (notes.isEmpty()) {
            textNext.text = "Tin tiếp theo: (chưa có nội dung)"
        } else {
            val next = notes[index % notes.size]
            textNext.text = "Tin tiếp theo:\n$next"
        }
    }

    override fun onPause() {
        super.onPause()
        getSharedPreferences("dailynote", Context.MODE_PRIVATE)
            .edit().putString("notes", editText.text.toString()).apply()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        data?.data?.let { uri: Uri ->
            when (requestCode) {
                pickNoteFileRequest -> {
                    try {
                        val text = contentResolver.openInputStream(uri)
                            ?.bufferedReader()?.use { it.readText() }
                        if (text != null) {
                            editText.setText(text.trim())
                            updateNextPreview()
                            Toast.makeText(this, "Đã nhập file, bấm Lưu để hoàn tất", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this, "Lỗi đọc file: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
                pickAvatarRequest -> {
                    try {
                        val file = File(filesDir, "avatar.png")
                        contentResolver.openInputStream(uri)?.use { input ->
                            file.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        loadAvatarPreview()
                        Toast.makeText(this, "Đã đổi ảnh đại diện", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(this, "Lỗi lưu ảnh: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    companion object {
        fun scheduleDailyAlarm(context: Context) {
            val prefs = context.getSharedPreferences("dailynote", Context.MODE_PRIVATE)
            val hour = prefs.getInt("hour", 22)
            val minute = prefs.getInt("minute", 0)

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, NoteReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent
                )
            }
        }
    }
}
