package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Formatters
import com.example.data.PlayXoPreferences
import com.example.ui.components.playXoTextFieldColors
import com.example.ui.i18n.PlayXoStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousMint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun SettingsScreen(
    strings: PlayXoStrings,
    prefs: PlayXoPreferences,
    onBack: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onAutoResumeChange: (Boolean) -> Unit,
    onCrossfadeChange: (Int) -> Unit = {},
    onHideShortAudioChange: (Boolean) -> Unit = {},
    onClearHistory: () -> Unit,
    onClearCache: () -> Unit,
    onVerifyCurrentPin: suspend (String) -> Boolean = { true },
    onResetPin: suspend (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    var showPinDialog by remember { mutableStateOf(false) }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var showConfirmClearHistory by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text(strings.settings, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Language selector
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = ElectricCyan)
                            Text(strings.language, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("en" to "English", "bn" to "বাংলা").forEach { (code, label) ->
                                val selected = prefs.languageCode == code
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) ElectricCyan else ObsidianElevated,
                                    border = BorderStroke(1.dp, if (selected) ElectricCyan else ObsidianOutline),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onLanguageChange(code) }
                                ) {
                                    Text(
                                        label,
                                        color = if (selected) ObsidianBg else TextPrimary,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Default Video speed (clearly labeled so users know music uses Vibe Mode speed!)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = ElectricCyan)
                            Column {
                                Text(strings.speedVideoOnly, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(strings.speedVideoOnlyDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                                val active = abs(prefs.defaultSpeed - spd) < 0.01f
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (active) ElectricCyan else ObsidianElevated,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onSpeedChange(spd) }
                                ) {
                                    Text(
                                        Formatters.formatSpeed(spd),
                                        color = if (active) ObsidianBg else TextPrimary,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Music Crossfade selector
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianOutline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = PulseCoral)
                            Column {
                                Text(strings.crossfade, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(strings.crossfadeDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(0, 2, 4, 6)) { sec ->
                                val active = prefs.crossfadeSeconds == sec
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (active) PulseCoral else ObsidianElevated,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onCrossfadeChange(sec) }
                                ) {
                                    Text(
                                        if (sec == 0) "Off" else "${sec}s",
                                        color = TextPrimary,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Hide Short Audio Clips (<15s) toggle
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianOutline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.FilterList, contentDescription = null, tint = LuminousMint)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.hideShortClips, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(strings.hideShortClipsDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = prefs.hideShortAudio,
                            onCheckedChange = onHideShortAudioChange,
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = LuminousMint)
                        )
                    }
                }
            }

            // Auto-resume toggle
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianOutline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ElectricCyan)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.autoResume, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(strings.autoResumeDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = prefs.autoResume,
                            onCheckedChange = onAutoResumeChange,
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = ElectricCyan)
                        )
                    }
                }
            }

            // Actions
            item {
                SettingsRowItem(Icons.Rounded.LockReset, strings.changePin, "Update your 4-digit private vault PIN") {
                    currentPin = ""
                    newPin = ""
                    pinError = null
                    showPinDialog = true
                }
            }
            item {
                SettingsRowItem(Icons.Rounded.DeleteSweep, strings.clearHistory, "Reset watch positions & continue list") {
                    showConfirmClearHistory = true
                }
            }
            item {
                SettingsRowItem(Icons.Rounded.CleaningServices, "Clear Thumbnail & Album Art Cache", "Free up cached video & music preview images") {
                    onClearCache()
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("PlayX Sonic Studio", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                    Text("v1.1 • Media3 Session • Vibe Engine • Synced Lyrics", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
        }
    }

    if (showConfirmClearHistory) {
        AlertDialog(
            onDismissRequest = { showConfirmClearHistory = false },
            containerColor = ObsidianElevated,
            title = { Text(strings.confirmClearHistoryTitle, color = TextPrimary) },
            text = { Text(strings.confirmClearHistoryBody, color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmClearHistory = false
                    onClearHistory()
                }) { Text("Clear", color = PulseCoral, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearHistory = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false; currentPin = ""; newPin = ""; pinError = null },
            containerColor = ObsidianElevated,
            title = { Text(strings.changePin, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (prefs.hasVaultPin) {
                        OutlinedTextField(
                            value = currentPin,
                            onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) { currentPin = it; pinError = null } },
                            label = { Text(strings.verifyCurrentPin) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            colors = playXoTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) { newPin = it; pinError = null } },
                        label = { Text("New 4-digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = playXoTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError != null) {
                        Text(pinError!!, color = PulseCoral, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newPin.length == 4 && (!prefs.hasVaultPin || currentPin.length == 4),
                    onClick = {
                        val old = currentPin
                        val next = newPin
                        scope.launch {
                            if (prefs.hasVaultPin && !onVerifyCurrentPin(old)) {
                                pinError = strings.wrongPin
                            } else {
                                showPinDialog = false
                                currentPin = ""
                                newPin = ""
                                pinError = null
                                onResetPin(next)
                            }
                        }
                    }
                ) { Text("Save PIN", color = ElectricCyan, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false; currentPin = ""; newPin = ""; pinError = null }) { Text("Cancel", color = PulseCoral) }
            }
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = ElectricCyan)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}
