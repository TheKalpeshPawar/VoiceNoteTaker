package com.thekalpeshpawar.recap.feature.settings.impl

import android.content.res.Resources
import androidx.annotation.RawRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Open-source licences screen: reads the licence texts shipped with the module and shows them. */
@Composable
internal fun LicencesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    val apacheLicence = remember { readRaw(resources, R.raw.feature_settings_impl_apache_license_2_0) }
    val protobufLicence = remember { readRaw(resources, R.raw.feature_settings_impl_protobuf_license) }
    LicencesContent(apacheLicence = apacheLicence, protobufLicence = protobufLicence, onBack = onBack, modifier = modifier)
}

private fun readRaw(resources: Resources, @RawRes id: Int): String =
    reflowLicence(resources.openRawResource(id).bufferedReader().use { it.readText() })

/**
 * [text] with each paragraph joined into one line and its runs of spaces collapsed, so it wraps to the screen;
 * paragraphs stay separated by a blank line. For example "Licensed under\n   the terms" becomes "Licensed under the terms".
 */
internal fun reflowLicence(text: String): String =
    text.trim()
        .split(Regex("\\n\\s*\\n"))
        .joinToString("\n\n") { paragraph -> paragraph.trim().replace(Regex("\\s+"), " ") }

/**
 * Recap's own licence, the notice of the one bundled library whose licence asks for it, and a note on the others.
 *
 * @param apacheLicence full text of the Apache License 2.0, the licence of Recap and of most of its libraries.
 * @param protobufLicence the Protocol Buffers copyright notice and BSD 3-Clause licence.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LicencesContent(
    apacheLicence: String,
    protobufLicence: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feature_settings_impl_licences)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.feature_settings_impl_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.feature_settings_impl_app_name), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.feature_settings_impl_recap_copyright), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(R.string.feature_settings_impl_other_libraries),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LicenceText(apacheLicence)
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text(stringResource(R.string.feature_settings_impl_protobuf), style = MaterialTheme.typography.titleLarge)
            LicenceText(protobufLicence)
        }
    }
}

@Composable
private fun LicenceText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
