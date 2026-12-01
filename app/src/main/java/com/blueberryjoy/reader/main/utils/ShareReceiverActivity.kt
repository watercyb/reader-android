package com.blueberryjoy.reader.main.utils

import android.R.attr.text
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.blueberryjoy.reader.main.MainActivity

class ShareReceiverActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleShareIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        if (intent.type?.startsWith("text/") != true) return

        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
        var url = extractUrl(sharedText)
        if (url == null) url = ""

        val targetIntent = Intent(this, MainActivity::class.java).apply {
            putExtra("shared_url", url)
            putExtra("shared_text", text)
            putExtra("shared_title", subject)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(targetIntent)
        finish()
    }

    private fun extractUrl(input: String): String? {
        val match = Regex("""https?://\S+""", RegexOption.IGNORE_CASE).find(input)
        // Trim common trailing punctuation if attached in prose
        return match?.value?.trimEnd('.', ',', ')', ']', '>', '"', '\'')
    }
}