package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Formatters
import com.example.data.PlayXoPreferences
import com.example.ui.PlayXoTab
import com.example.ui.components.PlayXoWordmark
import com.example.ui.i18n.PlayXoStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousMint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * PLAYit-style "Me" tab — Library summary, Private Folder lock, Cleaner,
 * Media Scanner, Language switch, and Settings launcher.
 */
@Composable
fun MeScreen(
    strings: PlayXoStrings,
    prefs: PlayXoPreferences,
    videoCount: Int,
    audioCount: Int,
    playlistCount: Int,
    privateCount: Int,
    recentCount: Int,
    totalMediaBytes: Long,
    cacheSizeBytes: Long,
    hasMediaPermission: Boolean,
    onRequestAutoScan: () -> Unit,
    onRescanMedia: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStream: () -> Unit,
    onOpenBrowseFiles: () -> Unit,
    onNavigateTab: (PlayXoTab) -> Unit,
    onLanguageToggle: (String) -> Unit,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    bottomContentPadding: Dp
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile / Brand Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(ElectricCyan.copy(alpha = 0.1f), PulseCoral.copy(alpha = 0.06f), ObsidianCard)))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayXoWordmark()
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onLanguageToggle(if (prefs.languageCode == "bn") "en" else "bn") }
                        ) {
                            Text(
                                text = if (prefs.languageCode == "bn") "বাংলা → EN" else "EN → বাংলা",
                                color = ElectricCyan,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MeStat(Icons.Rounded.VideoLibrary, videoCount.toString(), strings.video, ElectricCyan) { onNavigateTab(PlayXoTab.VIDEO) }
                        MeStat(Icons.Rounded.MusicNote, audioCount.toString(), strings.music, PulseCoral) { onNavigateTab(PlayXoTab.MUSIC) }
                        MeStat(Icons.Rounded.PlaylistPlay, playlistCount.toString(), strings.playlists, LuminousMint) { onNavigateTab(PlayXoTab.VIDEO) }
                        MeStat(Icons.Rounded.Lock, privateCount.toString(), strings.vault, SolarAmber, onOpenVault)
                    }

                    Text(
                        text = "Indexed Media: ${if (totalMediaBytes > 0L) Formatters.formatSize(totalMediaBytes) else "0 MB"}  •  Recent: $recentCount",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }
        }

        // Core PLAYit "Me" Shortcuts
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianOutline)
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    MeActionRow(
                        icon = Icons.Rounded.Lock,
                        title = strings.privateVault,
                        subtitle = "$privateCount hidden video(s) • PIN protected",
                        accent = SolarAmber,
                        onClick = onOpenVault,
                        testTag = "me_vault_row"
                    )
                    MeActionRow(
                        icon = Icons.Rounded.Refresh,
                        title = if (hasMediaPermission) "Rescan Phone Storage" else strings.allowAutoScan,
                        subtitle = if (hasMediaPermission) "Auto-detect new videos & audio" else "Grant media access for auto-scan",
                        accent = ElectricCyan,
                        onClick = { if (hasMediaPermission) onRescanMedia() else onRequestAutoScan() }
                    )
                    MeActionRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = "${strings.browseFiles} (Manual Import)",
                        subtitle = "Import MP4, MKV, FLV, MP3, M4A from Downloads",
                        accent = LuminousMint,
                        onClick = onOpenBrowseFiles
                    )
                    MeActionRow(
                        icon = Icons.Rounded.Link,
                        title = strings.streamUrl,
                        subtitle = strings.streamDesc,
                        accent = PulseCoral,
                        onClick = onOpenStream
                    )
                    MeActionRow(
                        icon = Icons.Rounded.History,
                        title = strings.continueWatching,
                        subtitle = "$recentCount recently played item(s)",
                        accent = TextSecondary,
                        onClick = { onNavigateTab(PlayXoTab.VIDEO) }
                    )
                }
            }
        }

        // Cleaner & Maintenance
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianOutline)
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    MeActionRow(
                        icon = Icons.Rounded.CleaningServices,
                        title = "Clear Thumbnail Cache",
                        subtitle = "Cached: ${if (cacheSizeBytes == 0L) "0 KB" else Formatters.formatSize(cacheSizeBytes)}",
                        accent = LuminousMint,
                        onClick = onClearCache
                    )
                    MeActionRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = strings.clearHistory,
                        subtitle = "Reset resume positions & history list",
                        accent = PulseCoral,
                        onClick = onClearHistory
                    )
                    MeActionRow(
                        icon = Icons.Rounded.Settings,
                        title = strings.settings,
                        subtitle = "Speed, auto-resume, language & Vault PIN",
                        accent = ElectricCyan,
                        onClick = onOpenSettings,
                        testTag = "me_settings_row"
                    )
                }
            }
        }

        item {
            Text(
                text = "PlayX v1.0 • Powered by Media3 ExoPlayer",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = TextMuted,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun MeStat(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
        Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun MeActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextMuted)
    }
}
