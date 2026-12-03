package com.example.ui

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.example.R

class CopyCoverLetterReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val textToCopy = intent?.getStringExtra(EXTRA_COPY_TEXT)
            ?.takeIf { it.isNotBlank() }
            ?: intent?.getStringExtra(EXTRA_COVER_LETTER).orEmpty()
        if (textToCopy.isBlank()) return

        val label = intent?.getStringExtra(EXTRA_COPY_LABEL).orEmpty().ifBlank { "Cover Letter" }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, textToCopy))

        val message = if (label == "Cover Letter") {
            context.getString(R.string.copied_check)
        } else {
            context.getString(R.string.copied_with_label, label)
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_COVER_LETTER = "extra_cover_letter"
        const val EXTRA_COPY_TEXT = "extra_copy_text"
        const val EXTRA_COPY_LABEL = "extra_copy_label"
    }
}
