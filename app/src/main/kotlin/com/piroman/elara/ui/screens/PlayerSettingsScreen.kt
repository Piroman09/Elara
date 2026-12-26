package com.piroman.elara.ui.screens

import android.content.Intent
import android.media.audiofx.AudioEffect
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import com.piroman.elara.BuildConfig
import com.piroman.elara.data.model.SpeedMode
import com.piroman.elara.data.model.ThemeMode
import com.piroman.elara.data.update.UpdateInstaller
import com.piroman.elara.data.update.UpdateState
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.AuraAmbientBackground
import com.piroman.elara.ui.components.AuraLargeTitle
import com.piroman.elara.ui.theme.AuraAccent
import com.piroman.elara.ui.theme.AuraAccentSoft
import com.piroman.elara.ui.theme.AuraAccentText
import com.piroman.elara.ui.theme.AuraError
import com.piroman.elara.ui.theme.AuraOnAccent
import com.piroman.elara.ui.theme.AuraOutline
import com.piroman.elara.ui.theme.AuraSurface
import com.piroman.elara.ui.theme.AuraTextPrimary
import com.piroman.elara.ui.theme.AuraTextSecondary
import com.piroman.elara.ui.theme.AuraTextTertiary

/**
 * Player Settings screen: grouped cards on the Aura canvas.
 *
 * Sections: APPEARANCE (theme), PLAYBACK (autoplay, smart shuffle, fade out, equalizer),
 * NETWORK (data saver) and UPDATES (app updater).
 * Each card has rounded corners and a 1 dp outline, and rows carry an
 * icon circle, title, description and a control.
 */
@Composable
fun PlayerSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val autoplay by viewModel.autoplayEnabled.collectAsState()
    val crossfade by viewModel.crossfadeSeconds.collectAsState()
    val smartShuffle by viewModel.smartShuffleEnabled.collectAsState()
    val dataSaver by viewModel.dataSaverEnabled.collectAsState()
    val speedMode by viewModel.speedMode.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        AuraAmbientBackground(Modifier.matchParentSize(), intensity = 0.45f)
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = AuraTextPrimary
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 100.dp)
            ) {
                item {
                    AuraLargeTitle(
                        "Player settings",
                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                    )
                }

                item { SectionHeader("APPEARANCE") }

                item {
                    SettingsCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconPill(Icons.Default.Contrast)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Theme",
                                    color = AuraTextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = when (themeMode) {
                                        ThemeMode.SYSTEM -> "Following your phone's setting"
                                        ThemeMode.LIGHT -> "Always light"
                                        ThemeMode.DARK -> "Always dark"
                                    },
                                    color = AuraTextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                        SegmentedChoice(
                            options = ThemeMode.entries,
                            selected = themeMode,
                            label = { it.label },
                            onSelect = { viewModel.setThemeMode(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }

                item { SectionHeader("PLAYBACK") }

                item {
                    SettingsCard {
                        // Segmented control rather than three switches: the modes
                        // are mutually exclusive states of one thing, and a switch
                        // grid would invite impossible combinations.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconPill(Icons.Default.Speed)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Speed",
                                    color = AuraTextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Slowed drops pitch, Nightcore lifts it.",
                                    color = AuraTextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                        SegmentedChoice(
                            options = SpeedMode.entries,
                            selected = speedMode,
                            label = { it.label },
                            onSelect = { viewModel.setSpeedMode(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }

                item {
                    SettingsCard {
                        ToggleRow(
                            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                            title = "Auto Play",
                            description = "Enqueue similar songs when the queue ends.",
                            checked = autoplay,
                            onCheckedChange = { viewModel.setAutoplay(it) }
                        )

                        DividerLine()

                        ToggleRow(
                            icon = Icons.Default.Shuffle,
                            title = "Smart Shuffle",
                            description = "Prioritise similar songs when shuffling.",
                            checked = smartShuffle,
                            onCheckedChange = { viewModel.setSmartShuffle(it) }
                        )

                        DividerLine()

                        SliderRow(
                            icon = Icons.Default.Timeline,
                            title = "Fade Out",
                            description = if (crossfade == 0) "Off" else "${crossfade}s fade at the end of a track",
                            value = crossfade.toFloat(),
                            valueRange = 0f..12f,
                            steps = 5, // 2s increments: 0,2,4,6,8,10,12
                            onValueChange = { viewModel.setCrossfade(it.toInt()) },
                            valueLabel = if (crossfade == 0) "Off" else "${crossfade}s"
                        )

                        DividerLine()

                        ChevronRow(
                            icon = Icons.Default.GraphicEq,
                            title = "Equalizer",
                            description = "System audio effects panel.",
                            onClick = {
                                val intent = Intent(
                                    AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL
                                ).apply {
                                    // Without the session id the panel opens unscoped —
                                    // and on some devices shows nothing at all — so
                                    // point it at our own playback.
                                    val session = viewModel.audioSessionId
                                    if (session > 0) {
                                        putExtra(AudioEffect.EXTRA_AUDIO_SESSION, session)
                                    }
                                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                                    putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                                }
                                runCatching {
                                    context.startActivity(intent)
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        "No equalizer available on this device",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }

                item { SectionHeader("NETWORK") }

                item {
                    SettingsCard {
                        ToggleRow(
                            icon = Icons.Default.NetworkCheck,
                            title = "Data Saver",
                            description = "Avoid background network use for autoplay and batch downloads.",
                            checked = dataSaver,
                            onCheckedChange = { viewModel.setDataSaver(it) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }

                item { SectionHeader("UPDATES") }

                item { UpdateCard(viewModel = viewModel) }

                // Which build is actually installed. This app is sideloaded, so
                // there is no store to tell you — and a fix that "isn't there" is
                // far more often a stale APK than a broken fix. The *presence* of
                // this line is itself the answer: builds before 2026-09-18 have no
                // footer at all, so if you cannot see it, you are running an old
                // build.
                item { Spacer(modifier = Modifier.height(28.dp)) }

                // The maker's mark: the only footer line, deliberately tiny so it
                // reads as a quiet signature rather than a feature of the screen.
                item {
                    Text(
                        text = "made with ❤️ by piroman",
                        color = AuraTextTertiary,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        color = AuraTextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AuraSurface)
            .border(1.dp, AuraOutline, RoundedCornerShape(16.dp)),
        content = content
    )
}

@Composable
private fun IconPill(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(AuraAccentSoft),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AuraAccentText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconPill(icon)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = AuraTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                color = AuraTextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AuraSurface,
                checkedTrackColor = AuraAccent,
                checkedBorderColor = AuraAccent,
                uncheckedThumbColor = AuraTextSecondary,
                uncheckedTrackColor = AuraAccentSoft,
                uncheckedBorderColor = AuraOutline
            )
        )
    }
}

@Composable
private fun SliderRow(
    icon: ImageVector,
    title: String,
    description: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    valueLabel: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconPill(icon)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = AuraTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    color = AuraTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            Text(
                text = valueLabel,
                color = AuraAccentText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Snap to even values (0, 2, 4, 6, 8, 10, 12)
        val snappedValue = (value / 2).toInt() * 2f

        Slider(
            value = snappedValue,
            onValueChange = { onValueChange((it / 2).toInt() * 2f) },
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = AuraAccent,
                activeTrackColor = AuraAccent,
                inactiveTrackColor = AuraAccentSoft
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Tick labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val labels = listOf("Off", "2s", "4s", "6s", "8s", "10s", "12s")
            labels.forEach { label ->
                Text(
                    text = label,
                    color = if (
                        (label == "Off" && snappedValue == 0f) ||
                        (label != "Off" && label.removeSuffix("s").toIntOrNull() == snappedValue.toInt())
                    ) AuraAccentText else AuraTextTertiary,
                    fontSize = 10.sp,
                    fontWeight = if (
                        (label == "Off" && snappedValue == 0f) ||
                        (label != "Off" && label.removeSuffix("s").toIntOrNull() == snappedValue.toInt())
                    ) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun ChevronRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconPill(icon)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = AuraTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                color = AuraTextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Icon(
            imageVector = Icons.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = AuraTextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun <T> SegmentedChoice(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) AuraAccent else Color.Transparent)
                    .clickable { onSelect(option) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label(option),
                    color = if (isSelected) AuraOnAccent else AuraTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun DividerLine() {
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 70.dp)
            .height(1.dp)
            .background(AuraOutline)
    )
}

@Composable
private fun UpdateCard(viewModel: MainViewModel) {
    val context = LocalContext.current
    val state by viewModel.updateState.collectAsState()
    val current = state
    val checkEnabled = current !is UpdateState.Checking &&
        current !is UpdateState.Downloading &&
        current !is UpdateState.ReadyToInstall

    SettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconPill(Icons.Default.SystemUpdate)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "App updates",
                        color = AuraTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Elara ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                        color = AuraTextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = updateStatusText(current),
                color = if (current is UpdateState.Failed) AuraError else AuraTextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { viewModel.checkForUpdates(force = true) },
                    enabled = checkEnabled
                ) {
                    Text(
                        text = "Check now",
                        color = if (checkEnabled) AuraAccentText else AuraTextTertiary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (current is UpdateState.ReadyToInstall) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { UpdateInstaller.install(context, current.apkPath) },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuraAccent,
                            contentColor = AuraOnAccent
                        )
                    ) {
                        Text("Install", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * One line of UPDATES-card status copy per manager state. Pure so the exact
 * strings (and the percent rounding) can be pinned by a JVM test.
 */
internal fun updateStatusText(state: UpdateState): String = when (state) {
    UpdateState.Idle -> "Update checks run automatically."
    UpdateState.Checking -> "Checking for updates…"
    UpdateState.UpToDate -> "You're on the latest version."
    UpdateState.Paused -> "Updates paused — Data Saver is on."
    is UpdateState.Downloading ->
        "Downloading Elara ${state.release.versionName}… ${(state.progress * 100f).roundToInt()}%"
    is UpdateState.ReadyToInstall -> "Elara ${state.release.versionName} is ready to install."
    is UpdateState.Failed -> state.message
}
