package com.desreader.app

import android.accessibilityservice.AccessibilityService
import android.speech.tts.TextToSpeech
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

class DesReaderService : AccessibilityService(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var lastSpokenText: String? = null
    private var lastSpokenTime: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val defaultLocale = Locale.getDefault()
            val langResult = tts?.setLanguage(defaultLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.US)
            }
            isTtsReady = true
            speak("DesReader aktif", force = true)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isTtsReady || event == null) return

        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_FOCUSED,
            AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED -> {
                val source = event.source ?: return
                val label = extractLabel(source)
                if (!label.isNullOrBlank()) {
                    speak(label)
                }
                @Suppress("DEPRECATION")
                source.recycle()
            }
        }
    }

    private fun extractLabel(node: AccessibilityNodeInfo): String? {
        val text = node.text?.toString()?.trim()
        val desc = node.contentDescription?.toString()?.trim()
        val base = when {
            !text.isNullOrEmpty() -> text
            !desc.isNullOrEmpty() -> desc
            else -> null
        } ?: return null

        val role = when {
            node.isCheckable -> if (node.isChecked) "dicentang" else "tidak dicentang"
            node.className?.toString()?.contains("Button", ignoreCase = true) == true -> "tombol"
            node.isEditable -> "kotak teks"
            else -> null
        }

        return if (role != null) "$base, $role" else base
    }

    private fun speak(text: String, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && text == lastSpokenText && (now - lastSpokenTime) < 1500L) {
            return
        }
        lastSpokenText = text
        lastSpokenTime = now
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "desreader_utterance")
    }

    override fun onInterrupt() {
        tts?.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.stop()
        tts?.shutdown()
        tts = null
        isTtsReady = false
    }
}
