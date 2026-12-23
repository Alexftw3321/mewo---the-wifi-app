package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.MewoAudioPlayer
import com.example.audio.MewoSound
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val QUICK_TRANSLATE_PROMPTS = listOf(
    "Want snacks?",
    "Time for bed",
    "Speed check!",
    "Good kitty"
)

internal data class MewoTranslation(
    val catSpeak: String,
    val sounds: List<MewoSound>
)

internal fun translateToMewoCatSpeak(input: String): MewoTranslation {
    val clean = input.trim()
    if (clean.isEmpty()) {
        return MewoTranslation(
            catSpeak = "mrrp~? >^.^< (paw taps waiting)",
            sounds = listOf(MewoSound.MRRP)
        )
    }
    val lower = clean.lowercase()
    val isQuestion = clean.contains('?')
    val isExcited = clean.contains('!')

    return when {
        listOf("snack", "treat", "food", "fish", "milk", "hungry", "eat", "tuna", "shrimp")
            .any { it in lower } -> MewoTranslation(
            catSpeak = "mrrp!! mew-mew-nom~ (=^･ω･^=) *pawing the bowl*",
            sounds = listOf(MewoSound.CHIRP, MewoSound.MEOW, MewoSound.PURR)
        )

        listOf("bed", "sleep", "nap", "night", "rest", "cozy", "tired")
            .any { it in lower } -> MewoTranslation(
            catSpeak = "purrrrr~ mrr~ *curls into warm loaf* (－ω－) zzZ",
            sounds = listOf(MewoSound.PURR, MewoSound.MRRP)
        )

        listOf("speed", "wifi", "ping", "fast", "net", "online", "connect")
            .any { it in lower } -> MewoTranslation(
            catSpeak = "ekekek! chirp-chirp!! *zooming packets at full whiskers* >^.^<",
            sounds = listOf(MewoSound.CHIRP, MewoSound.CHIRP, MewoSound.MEOW)
        )

        listOf("good", "cute", "love", "pet", "kitty", "cat", "mewo")
            .any { it in lower } -> MewoTranslation(
            catSpeak = "meoooow~ purr-purr~ *slow blink & headbonk* ♥(=^･^=)♥",
            sounds = listOf(MewoSound.MEOW, MewoSound.PURR)
        )

        else -> {
            val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
            val syllables = words.take(6).mapIndexed { idx, w ->
                val hash = (w.length + idx) % 4
                when (hash) {
                    0 -> "meow"
                    1 -> "mrrp"
                    2 -> "chirp"
                    else -> "purr"
                }
            }
            val punctuation = when {
                isQuestion && isExcited -> "?!"
                isQuestion -> "?"
                isExcited -> "!"
                else -> "~"
            }
            val voicePlan = syllables.take(3).map { token ->
                when (token) {
                    "mrrp" -> MewoSound.MRRP
                    "chirp" -> MewoSound.CHIRP
                    "purr" -> MewoSound.PURR
                    else -> MewoSound.MEOW
                }
            }
            MewoTranslation(
                catSpeak = "${syllables.joinToString("-")}$punctuation >^.^<",
                sounds = voicePlan.ifEmpty { listOf(MewoSound.MEOW) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MewoTranslatorCard() {
    val haptics = LocalHapticFeedback.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var inputText by remember { mutableStateOf("") }
    var translatedText by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }
    var speakJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    fun runTranslation(sourceText: String) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val result = translateToMewoCatSpeak(sourceText)
        translatedText = result.catSpeak
        copied = false
        speakJob?.cancel()
        speakJob = scope.launch {
            result.sounds.forEachIndexed { idx, sound ->
                MewoAudioPlayer.playSound(sound)
                if (idx < result.sounds.lastIndex) {
                    delay(260L)
                }
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mewo_translator_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.mewo_translator_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.mewo_translator_desc),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QUICK_TRANSLATE_PROMPTS.forEach { prompt ->
                    val selected = inputText == prompt
                    FilterChip(
                        selected = selected,
                        onClick = {
                            inputText = prompt
                            runTranslation(prompt)
                        },
                        label = {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text(stringResource(R.string.mewo_translator_input_label)) },
                placeholder = { Text(stringResource(R.string.mewo_translator_input_placeholder)) },
                maxLines = 2,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mewo_translator_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { runTranslation(inputText) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("mewo_translator_speak_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Pets,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.mewo_translator_translate_speak),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (translatedText.isNotEmpty()) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            clipboardManager.setText(AnnotatedString(translatedText))
                            copied = true
                        }
                    },
                    enabled = translatedText.isNotEmpty(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("mewo_translator_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            if (copied) R.string.mewo_translator_copied else R.string.mewo_translator_copy
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(
                    1.dp,
                    if (translatedText.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = translatedText.ifEmpty {
                        stringResource(R.string.mewo_translator_output_empty)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (translatedText.isNotEmpty()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .padding(12.dp)
                        .testTag("mewo_translator_output")
                )
            }
        }
    }
}
