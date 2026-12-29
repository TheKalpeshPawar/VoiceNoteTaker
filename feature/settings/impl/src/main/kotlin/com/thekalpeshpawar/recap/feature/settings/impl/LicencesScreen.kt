package com.thekalpeshpawar.recap.feature.settings.impl

import androidx.annotation.RawRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer

/** List of the open-source libraries in the app with their licences, read from the raw resource [libraries]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LicencesScreen(@RawRes libraries: Int, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val libs by produceLibraries(libraries)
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
        LibrariesContainer(libs, Modifier.fillMaxSize().padding(padding))
    }
}
