package com.bahoz.voyager.presentation.components

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bahoz.voyager.core.update.UpdateRelease
import com.bahoz.voyager.core.update.UpdateUiState
import kotlinx.coroutines.delay
import java.util.Locale

private const val AUTO_DISMISS_MS = 7_000L

@Composable
fun InAppUpdateBanner(
    state: UpdateUiState,
    onStartUpdate: (UpdateRelease) -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(state) {
        if (state is UpdateUiState.Available) { delay(AUTO_DISMISS_MS); onDismiss() }
    }
    AnimatedVisibility(
        visible = state !is UpdateUiState.Hidden,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        val isErr = state is UpdateUiState.Failed
        val bg = if (isErr) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh
        val fg = if (isErr) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
        val bd = (if (isErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary).copy(alpha = 0.42f)
        val icon = when (state) {
            is UpdateUiState.AwaitingPermission -> Icons.Rounded.Security
            is UpdateUiState.Failed -> Icons.Rounded.ErrorOutline
            else -> Icons.Rounded.SystemUpdate
        }
        val tint = if (isErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        val clickMod = when (state) {
            is UpdateUiState.Available -> Modifier.clickable { onStartUpdate(state.release) }
            is UpdateUiState.AwaitingPermission -> Modifier.clickable { onOpenPermissionSettings() }
            else -> Modifier
        }
        Surface(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).then(clickMod),
            shape = RoundedCornerShape(18.dp),
            color = bg, contentColor = fg,
            tonalElevation = 6.dp, shadowElevation = 8.dp,
            border = BorderStroke(1.dp, bd)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                    Column(Modifier.weight(1f)) {
                        when (state) {
                            is UpdateUiState.Available -> {
                                val sz = formatMb(state.release.fileSizeBytes)
                                val sub = buildString {
                                    append("İndirip kurmak için dokun")
                                    if (sz.isNotEmpty()) append(" · $sz")
                                    state.release.commitSummary?.let { append(" · $it") }
                                }
                                Text("Yeni güncelleme mevcut (#${state.release.buildNumber})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            is UpdateUiState.Downloading -> {
                                Text("Güncelleme indiriliyor... %${state.progressPercent}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("Build #${state.release.buildNumber}", style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.75f), maxLines = 1)
                            }
                            is UpdateUiState.AwaitingPermission -> {
                                Text("Tek seferlik yükleme izni gerekli", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("Ayarları açmak için dokun; dönünce kurulum başlar", style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.78f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            is UpdateUiState.Installing -> {
                                Text("Güncelleme kuruluyor...", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text("Build #${state.release.buildNumber} hazırlanıyor", style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.75f), maxLines = 1)
                            }
                            is UpdateUiState.Failed -> {
                                Text("Güncelleme tamamlanamadı", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(state.message, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.85f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            UpdateUiState.Hidden -> Unit
                        }
                    }
                    if (state is UpdateUiState.Available || state is UpdateUiState.AwaitingPermission || state is UpdateUiState.Failed) {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Kapat", modifier = Modifier.size(18.dp), tint = fg.copy(alpha = 0.75f))
                        }
                    }
                }
                when (state) {
                    is UpdateUiState.Downloading -> {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { state.progressPercent / 100f }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)))
                    }
                    is UpdateUiState.Installing -> {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)))
                    }
                    is UpdateUiState.Failed -> Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { onStartUpdate(state.release) }) { Text(if (state.hasCachedApk) "Tekrar kur" else "Tekrar dene") }
                    }
                    else -> Unit
                }
            }
        }
    }
}

private fun formatMb(bytes: Long): String =
    if (bytes <= 0L) "" else String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
