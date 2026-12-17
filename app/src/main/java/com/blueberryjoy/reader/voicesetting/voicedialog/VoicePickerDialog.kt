package com.blueberryjoy.reader.voicesetting.voicedialog

import android.app.Dialog
import android.content.Context
import android.speech.tts.Voice
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.blueberryjoy.reader.settings.ReaderSettings
import com.blueberryjoy.reader.utils.TextToSpeechManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale
import java.util.function.IntConsumer

/** Opens the standalone Compose voice picker from an Android activity. */
object VoicePickerDialog {
    @JvmStatic
    fun show(activity: ComponentActivity, onVoiceSelected: IntConsumer, onClosed: () -> Unit) {
        val original = TextToSpeechManager.getVoiceList().toList()
        val appLocale = AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()

        val dialog = Dialog(activity)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(
            ComposeView(activity).apply {
                setViewTreeLifecycleOwner(activity)
                setViewTreeSavedStateRegistryOwner(activity)
                setViewTreeViewModelStoreOwner(activity)
                setContent {
                    VoicePickerTheme {
                        val voices by produceState(emptyList()) {
                            value = withContext(Dispatchers.Default) {
                                sortedVoices(
                                    activity, original, appLocale
                                )
                            }
                        }
                        VoicePickerContent(
                            voices = voices,
                            selectedVoiceName = ReaderSettings.getVoiceName(),
                            // translate the sorted position back to the manager's index
                            onSelected = { i -> onVoiceSelected.accept(original.indexOf(voices[i])) },
                            onConfirm = { dialog.dismiss() })
                    }
                }
            })
        dialog.show()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout(
            (activity.resources.displayMetrics.widthPixels * 0.94f).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )

        dialog.setOnDismissListener { onClosed() }
    }

    private fun sortedVoices(
        context: Context, voices: List<Voice>, appLocale: Locale
    ): List<Voice> {
        val collator = Collator.getInstance(appLocale)
        val names = HashMap<String, String>()
        return voices.map { voice ->
            val locale = voice.locale.toString()
            val code = locale.substringBefore('_')
            val language = names.getOrPut(code) { context.getString(getLanguageNameRes(code)) }
            voice to collator.getCollationKey("$language$locale: ${voice.name}")
        }.sortedBy { it.second }.map { it.first }
    }
}
