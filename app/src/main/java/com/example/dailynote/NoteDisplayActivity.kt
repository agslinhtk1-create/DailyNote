package com.example.dailynote

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class NoteDisplayActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_note_display)

        val note = intent.getStringExtra("note") ?: ""
        val sender = intent.getStringExtra("sender") ?: "Doran"

        findViewById<TextView>(R.id.textNote).text = "$sender\n\n$note"

        Handler(Looper.getMainLooper()).postDelayed({
            finish()
        }, 20000)
    }
}