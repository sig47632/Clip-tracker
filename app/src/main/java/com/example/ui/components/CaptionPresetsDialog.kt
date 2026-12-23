package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClipPlatform

@Composable
fun CaptionPresetsDialog(
    templates: Map<ClipPlatform, String>,
    onSave: (Map<ClipPlatform, String>) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    var tiktok by remember(templates) {
        mutableStateOf(templates[ClipPlatform.TIKTOK] ?: ClipPlatform.TIKTOK.defaultCaptionTemplate)
    }
    var reels by remember(templates) {
        mutableStateOf(templates[ClipPlatform.REELS] ?: ClipPlatform.REELS.defaultCaptionTemplate)
    }
    var shorts by remember(templates) {
        mutableStateOf(templates[ClipPlatform.SHORTS] ?: ClipPlatform.SHORTS.defaultCaptionTemplate)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(stringResource(R.string.preset_caption_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.preset_caption_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = tiktok,
                    onValueChange = { tiktok = it },
                    label = { Text("TikTok") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_tiktok_input")
                )

                OutlinedTextField(
                    value = reels,
                    onValueChange = { reels = it },
                    label = { Text("Reels") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_reels_input")
                )

                OutlinedTextField(
                    value = shorts,
                    onValueChange = { shorts = it },
                    label = { Text("Shorts") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_shorts_input")
                )

                TextButton(
                    onClick = {
                        tiktok = ClipPlatform.TIKTOK.defaultCaptionTemplate
                        reels = ClipPlatform.REELS.defaultCaptionTemplate
                        shorts = ClipPlatform.SHORTS.defaultCaptionTemplate
                        onResetDefault()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.preset_caption_reset),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        mapOf(
                            ClipPlatform.TIKTOK to tiktok.trim(),
                            ClipPlatform.REELS to reels.trim(),
                            ClipPlatform.SHORTS to shorts.trim()
                        )
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("preset_save_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )
}
