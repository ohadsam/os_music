package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.log.Level
import com.ohadsam.osmusic.core.log.LogEntry
import com.ohadsam.osmusic.core.log.LogFormat

/** The log viewer: newest first, filter by level and text, copy / share / clear. Plain state in, lambdas out. */
@Composable
fun LogsScreen(entries: List<LogEntry>, level: Level, query: String, onLevel: (Level) -> Unit, onQuery: (String) -> Unit, onCopy: () -> Unit, onShare: () -> Unit, onClear: () -> Unit, onBack: () -> Unit, onWhatsApp: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            BackPill(onBack)
            Text(stringResource(R.string.logs_title), style = MaterialTheme.typography.headlineSmall)
        }
        ChoiceRow(
            listOf(Level.DEBUG.name to stringResource(R.string.logs_all), Level.INFO.name to stringResource(R.string.logs_info), Level.WARN.name to stringResource(R.string.logs_warn), Level.ERROR.name to stringResource(R.string.logs_error)),
            level.name,
        ) { onLevel(Level.valueOf(it)) }
        OutlinedTextField(query, onQuery, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.logs_search)) })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedBtn(stringResource(R.string.logs_copy), onCopy, Modifier.weight(1f))
            OutlinedBtn(stringResource(R.string.logs_share), onShare, Modifier.weight(1f))
            OutlinedBtn(stringResource(R.string.logs_clear), onClear, Modifier.weight(1f))
        }
        BigButton("💬 " + stringResource(R.string.logs_whatsapp), onWhatsApp, Modifier.fillMaxWidth()) // the easiest way to send the report to whoever helps
        if (entries.isEmpty()) Text(stringResource(R.string.logs_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        else CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(entries.take(300)) { e ->
                Text(LogFormat.line(e), fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp,
                    color = if (e.level == Level.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            }
        } }
    }
}
