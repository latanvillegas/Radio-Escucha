package studio.latanvillegas.openradio.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import studio.latanvillegas.openradio.R
import studio.latanvillegas.openradio.data.FeedbackKind
import studio.latanvillegas.openradio.data.StationFeedback
import studio.latanvillegas.openradio.data.appString

@Composable
internal fun StationFeedbackDialog(
    initial: StationFeedback = StationFeedback(FeedbackKind.SUGGEST),
    onDismiss: () -> Unit
) {
    val uri = LocalUriHandler.current
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var location by rememberSaveable { mutableStateOf(initial.location) }
    var website by rememberSaveable { mutableStateOf(initial.website) }
    var stream by rememberSaveable { mutableStateOf(initial.stream) }
    var logo by rememberSaveable { mutableStateOf(initial.logo) }
    var logoSource by rememberSaveable { mutableStateOf(initial.logoSource) }
    var frequency by rememberSaveable { mutableStateOf(initial.frequency) }
    var genre by rememberSaveable { mutableStateOf(initial.genre) }
    var language by rememberSaveable { mutableStateOf(initial.language) }
    var contact by rememberSaveable { mutableStateOf(initial.contact) }
    var details by rememberSaveable { mutableStateOf(initial.details) }
    var problem by rememberSaveable { mutableStateOf(initial.problem) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    val title = when (initial.kind) {
        FeedbackKind.SUGGEST -> R.string.feedback_suggest
        FeedbackKind.REPORT -> R.string.feedback_report
        FeedbackKind.CORRECT -> R.string.feedback_correct
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.feedback_privacy), style = MaterialTheme.typography.bodySmall)
                if (initial.kind != FeedbackKind.REPORT) Text(stringResource(R.string.feedback_incomplete),
                    style = MaterialTheme.typography.bodySmall)
                FeedbackField(name, { name = it }, R.string.feedback_name, 150)
                FeedbackField(location, { location = it }, R.string.feedback_location, 240)
                if (initial.kind == FeedbackKind.REPORT) {
                    val reasons = listOf("Does not play" to R.string.feedback_no_play,
                        "Playback interruptions" to R.string.feedback_interruptions,
                        "Wrong station plays" to R.string.feedback_wrong_station,
                        "Other playback issue" to R.string.feedback_other)
                    reasons.forEach { (code, label) ->
                        FilterChip(selected = problem == code, onClick = { problem = code },
                            label = { Text(stringResource(label)) })
                    }
                } else {
                    FeedbackField(website, { website = it }, R.string.feedback_website, 350)
                    FeedbackField(stream, { stream = it }, R.string.feedback_stream, 350)
                    FeedbackField(logo, { logo = it }, R.string.feedback_logo, 350)
                    FeedbackField(logoSource, { logoSource = it }, R.string.feedback_logo_source, 350)
                    FeedbackField(frequency, { frequency = it }, R.string.feedback_frequency, 60)
                    FeedbackField(genre, { genre = it }, R.string.ui_genero_categoria, 100)
                    FeedbackField(language, { language = it }, R.string.settings_language, 100)
                    FeedbackField(contact, { contact = it }, R.string.feedback_contact, 180)
                }
                FeedbackField(details, { details = it }, R.string.feedback_details, 500, singleLine = false)
                if (invalid) Text(stringResource(R.string.feedback_invalid), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val draft = initial.copy(name = name, location = location, website = website, stream = stream,
                    logo = logo, logoSource = logoSource, frequency = frequency, genre = genre,
                    language = language, contact = contact, details = details, problem = problem).draftUrl()
                if (draft == null) invalid = true else {
                    runCatching { uri.openUri(draft) }.onSuccess { onDismiss() }.onFailure {
                        Toast.makeText(context, context.appString(R.string.settings_link_error), Toast.LENGTH_SHORT).show()
                    }
                }
            }) { Text(stringResource(R.string.feedback_review_github)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cancelar)) } }
    )
}

@Composable
private fun FeedbackField(value: String, onChange: (String) -> Unit, label: Int, max: Int, singleLine: Boolean = true) {
    OutlinedTextField(value, { onChange(it.take(max)) }, label = { Text(stringResource(label)) },
        singleLine = singleLine, minLines = if (singleLine) 1 else 3, modifier = Modifier.fillMaxWidth())
}
