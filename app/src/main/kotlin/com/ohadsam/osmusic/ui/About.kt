package com.ohadsam.osmusic.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.BuildConfig
import com.ohadsam.osmusic.R

private const val ISSUES_URL = "https://github.com/ohadsam/os_music/issues"

/** About: name, version, the owner's required notice (rights, AI images, personal use) and where to report problems. */
@Composable
fun AboutScreen() {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME), color = MaterialTheme.colorScheme.secondary)
        Text(stringResource(R.string.about_rights), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.about_problems), style = MaterialTheme.typography.bodyLarge)
        BigButton(stringResource(R.string.about_report), { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ISSUES_URL))) })
    }
}
