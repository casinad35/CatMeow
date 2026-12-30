package com.miaoulink.ai.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miaoulink.ai.R
import com.miaoulink.ai.audio.AcousticReport
import com.miaoulink.ai.audio.AudioCapture
import com.miaoulink.ai.audio.CatCueGenerator
import com.miaoulink.ai.audio.CatMemory
import com.miaoulink.ai.audio.CatMeowsModel
import com.miaoulink.ai.audio.AcousticAnalyzer
import com.miaoulink.ai.audio.inferCue
import android.speech.tts.TextToSpeech
import com.miaoulink.ai.audio.LocalAudioPlayer
import com.miaoulink.ai.data.RecordingEntry
import com.miaoulink.ai.data.RecordingRepository
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class MainTab { LISTEN, RESPOND, HISTORY }

@Composable
fun MiaouLinkApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { RecordingRepository(context) }
    val audioPlayer = remember { LocalAudioPlayer() }
    val history = remember { mutableStateListOf<RecordingEntry>().apply { addAll(repository.load()) } }

    var selectedTab by remember { mutableStateOf(MainTab.LISTEN) }
    var hasMicPermission by remember {
        mutableStateOf(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var isRecording by remember { mutableStateOf(false) }
    var latestReport by remember { mutableStateOf<AcousticReport?>(null) }
    var statusText by remember { mutableStateOf(context.getString(R.string.status_ready)) }
    var humanPhrase by remember { mutableStateOf("") }
    var selectedCue by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<RecordingEntry?>(null) }

    var translation by remember { mutableStateOf<String?>(null) }
    val tts = remember { TextToSpeech(context.applicationContext) {} }
    DisposableEffect(tts) { onDispose { tts.shutdown() } }
    val say: (String) -> Unit = { tts.speak(it, TextToSpeech.QUEUE_FLUSH, null, "cat") }
    fun send(cue: String?) {
        if (cue == null) statusText = context.getString(R.string.no_suggestion)
        else if (cue == "pause") {
            audioPlayer.stop()
            statusText = context.getString(R.string.pause_sent)
        } else scope.launch {
            try {
                audioPlayer.play(withContext(Dispatchers.IO) { CatCueGenerator.generate(context, cue) })
                statusText = context.getString(R.string.cue_played)
            } catch (_: Exception) {
                statusText = context.getString(R.string.recording_error)
            }
        }
    }

    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.release() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (!granted) statusText = context.getString(R.string.permission_denied)
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val recognised = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!recognised.isNullOrBlank()) {
                humanPhrase = recognised
                selectedCue = null
                send(inferCue(recognised))
            } else {
                statusText = context.getString(R.string.status_speech_error)
            }
        } else {
            statusText = context.getString(R.string.status_speech_error)
        }
    }

    val startRecording: () -> Unit = {
        if (!hasMicPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else if (!isRecording) {
            scope.launch {
                isRecording = true
                statusText = context.getString(R.string.status_working)
                try {
                    val result = withContext(Dispatchers.IO) {
                        AudioCapture(repository.recordingsDirectory()).capture(seconds = 6)
                    }
                    val entry = RecordingEntry(
                        id = UUID.randomUUID().toString(),
                        fileName = result.file.name,
                        timestampMillis = System.currentTimeMillis(),
                        kind = result.report.kind,
                        rms = result.report.rms,
                        zeroCrossingRate = result.report.zeroCrossingRate,
                        estimatedPitchHz = result.report.estimatedPitchHz
                    )
                    if (history.size >= 50) {
                        val oldest = history.lastOrNull { it.label == null } ?: history.last()
                        repository.delete(oldest)
                        history.remove(oldest)
                    }
                    history.add(0, entry)
                    repository.save(history.toList())
                    latestReport = result.report
                    val past = history.drop(1).filter { it.label != null }.reversed()
                    val guess = withContext(Dispatchers.IO) {
                        fun read(f: java.io.File) = f.takeIf { it.exists() }
                            ?.readBytes()?.let { CatMemory.features(it.copyOfRange(44, it.size), 16_000) }
                        read(result.file)?.let { now ->
                            CatMemory.guess(past.mapNotNull { e ->
                                read(repository.audioFile(e))?.let { CatMemory.Example(e.label!!, it) }
                            }, now)
                        }
                    }
                    val name = guess?.label
                    translation = when {
                        guess == null -> context.getString(R.string.tr_silent)
                        name != null -> context.getString(labelText(name)) + "\n" +
                            context.getString(R.string.tr_score, guess.correct, guess.trials, guess.baseline)
                        else -> context.getString(R.string.tr_unknown, past.size)
                    }
                    if (guess != null && name == null) {
                        val other = withContext(Dispatchers.IO) {
                            val pcm = AcousticAnalyzer.activeSegment(result.file.readBytes().let { it.copyOfRange(44, it.size) }, 16_000)
                            // 16 kHz to 8 kHz: average each pair of samples.
                            val half = ByteArray(pcm.size / 4 * 2)
                            for (i in 0 until half.size / 2) {
                                fun at(j: Int) = (pcm[2 * j + 1].toInt() shl 8) or (pcm[2 * j].toInt() and 255)
                                val v = (at(2 * i) + at(2 * i + 1)) / 2
                                half[2 * i] = v.toByte(); half[2 * i + 1] = (v shr 8).toByte()
                            }
                            runCatching { CatMeowsModel(context.assets.open("catmeows_model.csv").bufferedReader().use { it.readText() }).predict(half) }.getOrNull()
                        }
                        if (other != null) translation += "\n\n" + context.getString(R.string.cm_estimate,
                            context.getString(listOf(R.string.cm_brush, R.string.label_food, R.string.cm_alone)[other]))
                    }
                    say(translation!!.substringBefore("\n"))
                    statusText = context.getString(R.string.recording_saved)
                } catch (_: Exception) {
                    statusText = context.getString(R.string.recording_error)
                } finally {
                    isRecording = false
                }
            }
        }
    }

    val dictatePhrase: () -> Unit = {
        if (!hasMicPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            val languageCode = if (context.resources.configuration.locales[0].language == "fr") "fr-FR" else "en-US"
            val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
                putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.phrase_label))
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            try {
                speechLauncher.launch(speechIntent)
            } catch (_: Exception) {
                statusText = context.getString(R.string.status_speech_unavailable)
            }
        }
    }

    val playCue: () -> Unit = { send(selectedCue ?: inferCue(humanPhrase)) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == MainTab.LISTEN,
                    onClick = { selectedTab = MainTab.LISTEN },
                    icon = { Icon(painterResource(R.drawable.ic_paw), null) },
                    label = { Text(stringResource(R.string.tab_listen)) }
                )
                NavigationBarItem(
                    selected = selectedTab == MainTab.RESPOND,
                    onClick = { selectedTab = MainTab.RESPOND },
                    icon = { Icon(painterResource(R.drawable.ic_speak), null) },
                    label = { Text(stringResource(R.string.tab_speak)) }
                )
                NavigationBarItem(
                    selected = selectedTab == MainTab.HISTORY,
                    onClick = { selectedTab = MainTab.HISTORY },
                    icon = { Icon(painterResource(R.drawable.ic_history), null) },
                    label = { Text(stringResource(R.string.tab_history)) }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Header()
            if (selectedTab == MainTab.LISTEN) CatCard(history.count { it.label != null })
            when (selectedTab) {
                MainTab.LISTEN -> ListenScreen(
                    isRecording = isRecording,
                    report = latestReport,
                    onRecord = startRecording
                )
                else -> Unit
            }
            when (selectedTab) {
                MainTab.LISTEN -> Unit
                MainTab.RESPOND -> RespondScreen(
                    phrase = humanPhrase,
                    onPhraseChange = { humanPhrase = it; selectedCue = null },
                    selectedCue = selectedCue,
                    onCueSelect = { selectedCue = it },
                    onDictate = dictatePhrase,
                    onPlayCue = playCue
                )
                MainTab.HISTORY -> HistoryScreen(
                    entries = history,
                    repository = repository,
                    audioPlayer = audioPlayer,
                    onDelete = { pendingDelete = it }
                )
            }
            if (selectedTab == MainTab.LISTEN && !isRecording && latestReport != null) translation?.let { text ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text.substringBefore("\n"), style = MaterialTheme.typography.headlineSmall)
                        if ("\n" in text) Text(text.substringAfter("\n"))
                    }
                }
                OutlinedButton(onClick = { say(text.substringBefore("\n")) }) { Text(stringResource(R.string.tr_read)) }
                Text(stringResource(R.string.tr_teach))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("food", "play", "door", "cuddle", "other").forEach { id ->
                        FilterChip(selected = history.firstOrNull()?.label == id, onClick = {
                            history.firstOrNull()?.let { history[0] = it.copy(label = id); repository.save(history.toList()) }
                        }, label = { Text(stringResource(labelText(id))) })
                    }
                }
                latestReport?.let { AnalysisCard(it) }
            }
            StatusLine(statusText)
            if (selectedTab == MainTab.HISTORY) PrivacyCard()
            Spacer(Modifier.height(6.dp))
        }
    }

    val entryToDelete = pendingDelete
    if (entryToDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    latestReport = null
                    repository.delete(entryToDelete)
                    history.remove(entryToDelete)
                    repository.save(history.toList())
                    pendingDelete = null
                    statusText = context.getString(R.string.recording_deleted)
                }) {
                    Text(stringResource(R.string.confirm_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun CatCard(examples: Int) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cat", 0) }
    var name by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it.take(30); prefs.edit().putString("name", name).apply() },
                Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.cat_name)) }, singleLine = true)
            LinearProgressIndicator(progress = { (examples / 15f).coerceAtMost(1f) }, modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.cat_progress, examples), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Header() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_paw), null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(stringResource(R.string.tagline), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ListenScreen(
    isRecording: Boolean,
    report: AcousticReport?,
    onRecord: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.listen_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.listen_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(painterResource(R.drawable.ic_paw), null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.audio_file), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Button(onClick = onRecord, enabled = !isRecording, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isRecording) stringResource(R.string.recording_button) else stringResource(R.string.record_button))
                }
                Text(stringResource(R.string.permission_text), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }


    }
}

@Composable
private fun AnalysisCard(report: AcousticReport) {
    val (title, detail) = when (report.kind) {
        "tonal" -> stringResource(R.string.kind_tonal_title) to stringResource(R.string.kind_tonal_detail)
        "low_continuous" -> stringResource(R.string.kind_low_title) to stringResource(R.string.kind_low_detail)
        "broadband" -> stringResource(R.string.kind_noise_title) to stringResource(R.string.kind_noise_detail)
        "quiet" -> stringResource(R.string.kind_quiet_title) to stringResource(R.string.kind_quiet_detail)
        else -> stringResource(R.string.kind_uncertain_title) to stringResource(R.string.kind_uncertain_detail)
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${stringResource(R.string.analysis_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
            Text(detail, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.height(2.dp))
            val locale = Locale.getDefault()
            Text(stringResource(R.string.signal_level, String.format(locale, "%.4f", report.rms)), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.zero_crossing, String.format(locale, "%.3f", report.zeroCrossingRate)), style = MaterialTheme.typography.bodySmall)
            Text(
                if (report.estimatedPitchHz != null) stringResource(R.string.estimated_pitch, report.estimatedPitchHz)
                else stringResource(R.string.pitch_unavailable),
                style = MaterialTheme.typography.bodySmall
            )
            Text(stringResource(R.string.analysis_disclaimer), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun RespondScreen(
    phrase: String,
    onPhraseChange: (String) -> Unit,
    selectedCue: String?,
    onCueSelect: (String) -> Unit,
    onDictate: () -> Unit,
    onPlayCue: () -> Unit
) {
    val inferred = remember(phrase) { inferCue(phrase) }
    val inferredLabel = inferred?.let { cueLabel(it) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.respond_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.respond_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)

        OutlinedTextField(
            value = phrase,
            onValueChange = onPhraseChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.phrase_label)) },
            minLines = 2,
            maxLines = 4
        )
        OutlinedButton(onClick = onDictate, modifier = Modifier.fillMaxWidth()) {
            Text("${stringResource(R.string.dictate_button)}")
        }
        Text(stringResource(R.string.dictation_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.choose_cue), fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = selectedCue == "food", onClick = { onCueSelect("food") }, label = { Text(stringResource(R.string.label_food)) })
                    FilterChip(selected = selectedCue == "play", onClick = { onCueSelect("play") }, label = { Text(stringResource(R.string.cue_play)) })
                    FilterChip(selected = selectedCue == "attention", onClick = { onCueSelect("attention") }, label = { Text(stringResource(R.string.cue_attention)) })
                    FilterChip(selected = selectedCue == "calm", onClick = { onCueSelect("calm") }, label = { Text(stringResource(R.string.cue_calm)) })
                    FilterChip(selected = selectedCue == "pause", onClick = { onCueSelect("pause") }, label = { Text(stringResource(R.string.cue_pause)) })
                }
                if (inferredLabel != null) {
                    Text(stringResource(R.string.suggested_cue, inferredLabel), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                } else {
                    Text(stringResource(R.string.no_suggestion), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = onPlayCue, modifier = Modifier.fillMaxWidth()) {
                    Text("${stringResource(R.string.play_cue_button)}")
                }
            }
        }

        WarningCard(
            title = stringResource(R.string.cue_warning),
            detail = stringResource(R.string.sound_limit)
        )
    }
}

@Composable
private fun cueLabel(cue: String): String = when (cue) {
    "food" -> stringResource(R.string.label_food)
    "play" -> stringResource(R.string.cue_play)
    "attention" -> stringResource(R.string.cue_attention)
    "calm" -> stringResource(R.string.cue_calm)
    else -> stringResource(R.string.cue_pause)
}

@Composable
private fun HistoryScreen(
    entries: List<RecordingEntry>,
    repository: RecordingRepository,
    audioPlayer: LocalAudioPlayer,
    onDelete: (RecordingEntry) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.history_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        if (entries.isEmpty()) {
            Card {
                Text(
                    stringResource(R.string.history_empty),
                    modifier = Modifier.padding(20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            entries.forEach { entry ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(reportTitle(entry.kind), fontWeight = FontWeight.SemiBold)
                        Text(
                            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
                                .format(Date(entry.timestampMillis)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val file = repository.audioFile(entry)
                                    audioPlayer.play(file)
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("${stringResource(R.string.play_recording)}") }
                            TextButton(onClick = { onDelete(entry) }) {
                                Text(stringResource(R.string.delete_recording))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun reportTitle(kind: String): String = when (kind) {
    "tonal" -> stringResource(R.string.kind_tonal_title)
    "low_continuous" -> stringResource(R.string.kind_low_title)
    "broadband" -> stringResource(R.string.kind_noise_title)
    "quiet" -> stringResource(R.string.kind_quiet_title)
    else -> stringResource(R.string.kind_uncertain_title)
}

@Composable
private fun WarningCard(title: String, detail: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$title", fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PrivacyCard() {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${stringResource(R.string.privacy_title)}", fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.privacy_text), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun StatusLine(statusText: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(statusText, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), style = MaterialTheme.typography.bodySmall)
    }
}

private fun labelText(id: String): Int = when (id) {
    "food" -> R.string.label_food
    "play" -> R.string.cue_play
    "door" -> R.string.label_door
    "cuddle" -> R.string.label_cuddle
    else -> R.string.label_other
}
