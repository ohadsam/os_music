package com.ohadsam.osmusic.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R

/** Opens the phone's speech recogniser and hands the words to [onWords]; returns the function that starts it (a no-op where there is no activity to host the voice screen, e.g. screenshot previews). */
@Composable
fun rememberVoiceListener(onWords: (String) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    if (androidx.activity.compose.LocalActivityResultRegistryOwner.current == null) return {}
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val said = if (r.resultCode == Activity.RESULT_OK) r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty() else ""
        if (said.isNotEmpty()) onWords(said)
    }
    val noVoice = stringResource(R.string.search_voice_none)
    val prompt = stringResource(R.string.search_voice_prompt)
    return {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, ctx.resources.configuration.locales[0].toLanguageTag())
            .putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
        runCatching { launcher.launch(i) }.onFailure { android.widget.Toast.makeText(ctx, noVoice, android.widget.Toast.LENGTH_LONG).show() }
    }
}

/**
 * A search box with an X that clears the text (shown only when there is text) and, when [onVoice] is given, a microphone: it opens the phone's own speech
 * recogniser (it listens until a short silence, then returns the words) and passes the words to [onVoice], which runs the search. No microphone permission is needed
 * because the recogniser is the system's own screen; if the phone has none, a short message says so.
 */
@Composable
fun SearchTextField(
    value: String, onValue: (String) -> Unit, label: String, modifier: Modifier = Modifier, onVoice: ((String) -> Unit)? = null,
    onSearch: (() -> Unit)? = null, shape: Shape = MaterialTheme.shapes.small, leading: (@Composable () -> Unit)? = null,
) {
    val ctx = LocalContext.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current; val focus = androidx.compose.ui.platform.LocalFocusManager.current
    // Screenshot previews have no activity to host the voice screen: the microphone is simply left out there.
    val canVoice = onVoice != null && androidx.activity.compose.LocalActivityResultRegistryOwner.current != null
    val launcher = if (canVoice) rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val said = if (r.resultCode == Activity.RESULT_OK) r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty() else ""
        if (said.isNotEmpty()) onVoice?.invoke(said)
    } else null
    val clearCd = stringResource(R.string.search_clear_cd)
    val micCd = stringResource(R.string.search_voice_cd)
    val noVoice = stringResource(R.string.search_voice_none)
    val prompt = stringResource(R.string.search_voice_prompt)
    OutlinedTextField(
        value, onValue, modifier, singleLine = true, shape = shape, label = { Text(label) }, leadingIcon = leading,
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (value.isNotEmpty()) Box(Modifier.size(48.dp).clickable(role = Role.Button) { onValue("") }.semantics { contentDescription = clearCd }, contentAlignment = Alignment.Center) { Text("✕", style = MaterialTheme.typography.titleMedium) }
                if (launcher != null) Box(Modifier.size(48.dp).clickable(role = Role.Button) {
                    val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, ctx.resources.configuration.locales[0].toLanguageTag())
                        .putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
                        .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
                    runCatching { launcher.launch(i) }.onFailure { android.widget.Toast.makeText(ctx, noVoice, android.widget.Toast.LENGTH_LONG).show() }
                }.semantics { contentDescription = micCd }, contentAlignment = Alignment.Center) { Text("🎤", style = MaterialTheme.typography.titleMedium) }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke(); keyboard?.hide(); focus.clearFocus() }), // the keyboard's own Search key runs the search (or, for a filter that shows results as you type, just closes the keyboard)
    )
}
