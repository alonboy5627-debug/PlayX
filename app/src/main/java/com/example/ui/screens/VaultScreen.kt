package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MediaItemEntity
import com.example.ui.i18n.PlayXoStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun VaultScreen(
    strings: PlayXoStrings,
    hasPin: Boolean,
    isUnlocked: Boolean,
    privateItems: List<MediaItemEntity>,
    onBack: () -> Unit,
    onSetupPin: suspend (String) -> Unit,
    onUnlockPin: suspend (String) -> Boolean,
    onLockVault: () -> Unit,
    onAddPrivateVideo: () -> Unit,
    onPlayPrivate: (MediaItemEntity) -> Unit,
    onMorePrivate: (MediaItemEntity) -> Unit,
    bottomContentPadding: Dp
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (!isUnlocked) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text(strings.privateVault, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                VaultPinLockView(
                    strings = strings,
                    hasPin = hasPin,
                    onSetupPin = onSetupPin,
                    onUnlockPin = onUnlockPin,
                    bottomPadding = 24.dp
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                        }
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(strings.privateVault, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onAddPrivateVideo, modifier = Modifier.testTag("vault_add_video")) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.addPrivateVideo, tint = ElectricCyan)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PulseCoral.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, PulseCoral.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onLockVault)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = PulseCoral, modifier = Modifier.size(14.dp))
                            Text(strings.lockNow, color = PulseCoral, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (privateItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_vault_shield_1798458409844) else null
                        AsyncImage(
                            model = R.drawable.img_vault_shield_1798458409844,
                            contentDescription = "Private vault shield",
                            placeholder = preview,
                            error = preview,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(150.dp)
                        )
                        Text("Vault is Empty", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            "Videos added here are copied into PlayX private storage and hidden from your library.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onAddPrivateVideo,
                            colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianBg)
                        ) {
                            Text(strings.addPrivateVideo, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(privateItems, key = { it.id }) { item ->
                        MediaListRow(
                            item = item,
                            onClick = { onPlayPrivate(item) },
                            onMore = { onMorePrivate(item) }
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
private fun VaultPinLockView(
    strings: PlayXoStrings,
    hasPin: Boolean,
    onSetupPin: suspend (String) -> Unit,
    onUnlockPin: suspend (String) -> Boolean,
    bottomPadding: Dp
) {
    val scope = rememberCoroutineScope()
    var entered by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val heading = when {
        !hasPin && firstPin == null -> strings.createPin
        !hasPin && firstPin != null -> strings.confirmPin
        else -> strings.enterPin
    }

    fun onDigit(digit: String) {
        if (entered.length >= 4) return
        errorMsg = null
        val updated = entered + digit
        entered = updated
        if (updated.length == 4) {
            scope.launch {
                if (!hasPin) {
                    if (firstPin == null) {
                        firstPin = updated
                        entered = ""
                    } else if (firstPin == updated) {
                        onSetupPin(updated)
                    } else {
                        errorMsg = "PINs did not match. Start again."
                        firstPin = null
                        entered = ""
                    }
                } else {
                    val ok = onUnlockPin(updated)
                    if (!ok) {
                        errorMsg = strings.wrongPin
                        entered = ""
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 24.dp)
            .padding(bottom = bottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_vault_shield_1798458409844) else null
        AsyncImage(
            model = R.drawable.img_vault_shield_1798458409844,
            contentDescription = "Private vault shield",
            placeholder = preview,
            error = preview,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(136.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(heading, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            errorMsg ?: strings.pinHint,
            style = MaterialTheme.typography.bodySmall,
            color = if (errorMsg != null) PulseCoral else TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))

        // PIN Dots
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            repeat(4) { idx ->
                val filled = idx < entered.length
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (filled) ElectricCyan else ObsidianCard)
                        .border(1.5.dp, if (filled) ElectricCyan else ObsidianOutline, CircleShape)
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        // Numeric Keypad
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "DEL")
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    row.forEach { key ->
                        when (key) {
                            "" -> Spacer(Modifier.size(66.dp))
                            "DEL" -> {
                                Surface(
                                    shape = CircleShape,
                                    color = ObsidianCard,
                                    border = BorderStroke(1.dp, ObsidianOutline),
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                            errorMsg = null
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete", tint = TextSecondary)
                                    }
                                }
                            }
                            else -> {
                                Surface(
                                    shape = CircleShape,
                                    color = ObsidianElevated,
                                    border = BorderStroke(1.dp, ObsidianOutline),
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(CircleShape)
                                        .clickable { onDigit(key) }
                                        .testTag("pin_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Salted SHA-256 local PIN protection", style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}
