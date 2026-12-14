package com.weekstep.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.weekstep.BuildConfig
import com.weekstep.R

object AboutLinks { const val AUTHOR = "https://github.com/STYL15HH1" }

@Composable internal fun AboutScreen(onBack: () -> Unit) {
    val uri = LocalUriHandler.current
    var linkError by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onBack) { Text(stringResource(R.string.back)) }
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.version, BuildConfig.VERSION_NAME))
        Text(stringResource(R.string.author), style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = { linkError = runCatching { uri.openUri(AboutLinks.AUTHOR) }.isFailure }) {
            Text(stringResource(R.string.author_name))
        }
        Text(stringResource(R.string.author_url), style = MaterialTheme.typography.bodySmall)
        if (linkError) Text(stringResource(R.string.link_error))
        HorizontalDivider()
        Text(stringResource(R.string.source_code), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.source_repository))
        Text(stringResource(R.string.open_source_licenses), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.license_notice))
        Text(stringResource(R.string.privacy), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.privacy_body))
    }
}
