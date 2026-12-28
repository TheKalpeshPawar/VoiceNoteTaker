package com.thekalpeshpawar.recap.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** What the line under an [ApiKeyField] says about the key. */
enum class KeyFieldStatus {
    /** Nothing has been checked yet. */
    NONE,

    /** The key is being checked with Gemini. */
    CHECKING,

    /** Gemini accepted the key. */
    VALID,

    /** Gemini rejected the key. */
    REJECTED,

    /** The key was saved without a check, because the phone is offline. */
    SAVED_UNCHECKED,
}

/** A masked field for a Gemini API key with a paste button, and a line for [status]. */
@Composable
fun ApiKeyField(
    value: String,
    onValueChange: (String) -> Unit,
    status: KeyFieldStatus,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(stringResource(R.string.core_ui_api_key_label)) },
            placeholder = { Text("AIzaSy…") },
            singleLine = true,
            isError = status == KeyFieldStatus.REJECTED,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = {
                    scope.launch {
                        val pasted = clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)?.text?.toString()
                        if (pasted != null) onValueChange(pasted.trim())
                    }
                }) {
                    Icon(Icons.Outlined.ContentPaste, contentDescription = stringResource(R.string.core_ui_paste))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        when (status) {
            KeyFieldStatus.NONE -> Text(
                text = stringResource(R.string.core_ui_api_key_stored),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            KeyFieldStatus.CHECKING -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text(stringResource(R.string.core_ui_api_key_checking), style = MaterialTheme.typography.bodySmall)
            }
            KeyFieldStatus.VALID -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.core_ui_api_key_valid),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            KeyFieldStatus.REJECTED -> Text(
                text = stringResource(R.string.core_ui_api_key_rejected),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            KeyFieldStatus.SAVED_UNCHECKED -> Text(
                text = stringResource(R.string.core_ui_api_key_saved_unchecked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Address of the Google AI Studio page where a free Gemini API key is created. */
const val AI_STUDIO_KEY_URL = "https://aistudio.google.com/apikey"
