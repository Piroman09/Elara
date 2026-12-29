package com.piroman.elara.ui.screens

import android.content.Intent
import android.media.audiofx.AudioEffect
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.BuildConfig
import com.piroman.elara.data.model.SpeedMode
import com.piroman.elara.data.model.ThemeMode
import com.piroman.elara.data.update.UpdateInstaller
import com.piroman.elara.data.update.UpdateState
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCompactHeader
import com.piroman.elara.ui.components.ElaraDivider
import com.piroman.elara.ui.components.ElaraIcons
import com.piroman.elara.ui.components.ElaraPill
import com.piroman.elara.ui.components.ElaraSegmented
import com.piroman.elara.ui.components.ElaraSlider
import com.piroman.elara.ui.components.ElaraSwitch
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.theme.ElaraTheme
import kotlin.math.roundToInt

/**
 * Player Settings screen: grouped cards on the Elara canvas.
 *
 * Sections: APPEARANCE (theme), PLAYBACK (speed, autoplay, smart shuffle,
 * fade out, equalizer), NETWORK (data saver) and UPDATES (app updater).
 * Each card has rounded corners and rows carry an accent icon circle, title,
 * description and a control.
 */
@Composable
fun PlayerSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val colors = ElaraTheme.colors
    val context = LocalContext.current
    val autoplay by viewModel.autoplayEnabled.collectAsState()
    val crossfade by viewModel.crossfadeSeconds.collectAsState()
    val smartShuffle by viewModel.smartShuffleEnabled.collectAsState()
    val dataSaver by viewModel.dataSaverEnabled.collectAsState()
    val speedMode by viewModel.speedMode.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ElaraCompactHeader(
                title = "Player settings",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = bottomPadding
                )
            ) {
                item { SectionHeader("APPEARANCE") }

                item {
                    SettingsCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 10.dp,
                                    bottom = 8.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconPill(Icons.Default.Contrast)
                            Spacer(modifier = Modifier.width(12.dp))
                            SettingLabels(
                                title = "Theme",
                                description = when (themeMode) {
                                    ThemeMode.SYSTEM -> "Following your phone's setting"
                                    ThemeMode.LIGHT -> "Always light"
                                    ThemeMode.DARK -> "Always dark"
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ElaraSegmented(
                            options = ThemeMode.entries,
                            selected = themeMode,
                            label = { it.label },
                            onSelect = { viewModel.setThemeMode(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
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
                                .padding(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 10.dp,
                                    bottom = 8.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconPill(Icons.Default.Speed)
                            Spacer(modifier = Modifier.width(12.dp))
                            SettingLabels(
                                title = "Speed",
                                description = "Slowed drops pitch, Nightcore lifts it.",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ElaraSegmented(
                            options = SpeedMode.entries,
                            selected = speedMode,
                            label = { it.label },
                            onSelect = { viewModel.setSpeedMode(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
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
                        style = ElaraTheme.type.rowSubtitle.copy(
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        ),
                        color = colors.textSecondary,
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
    val colors = ElaraTheme.colors
    Text(
        text = text.uppercase(),
        style = ElaraTheme.type.albumOverline,
        color = colors.textSecondary,
        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val colors = ElaraTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.chrome),
        content = content
    )
}

@Composable
private fun IconPill(icon: ImageVector) {
    val colors = ElaraTheme.colors
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(colors.accentSoft),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingLabels(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    Column(modifier = modifier) {
        Text(
            text = title,
            style = ElaraTheme.type.rowTitle,
            color = colors.textPrimary
        )
        Text(
            text = description,
            style = ElaraTheme.type.rowSubtitle,
            color = colors.textSecondary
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconPill(icon)
        Spacer(modifier = Modifier.width(12.dp))
        SettingLabels(
            title = title,
            description = description,
            modifier = Modifier.weight(1f)
        )
        ElaraSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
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
    val colors = ElaraTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconPill(icon)
            Spacer(modifier = Modifier.width(12.dp))
            SettingLabels(
                title = title,
                description = description,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueLabel,
                style = ElaraTheme.type.action,
                color = colors.accent
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Snap to even values (0, 2, 4, 6, 8, 10, 12)
        val snappedValue = (value / 2).toInt() * 2f

        ElaraSlider(
            value = snappedValue,
            onValueChange = { onValueChange((it / 2).toInt() * 2f) },
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.fillMaxWidth()
        )

        // Tick labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val labels = listOf("Off", "2s", "4s", "6s", "8s", "10s", "12s")
            labels.forEach { label ->
                val selected =
                    (label == "Off" && snappedValue == 0f) ||
                        (label != "Off" &&
                            label.removeSuffix("s").toIntOrNull() == snappedValue.toInt())
                Text(
                    text = label,
                    style = ElaraTheme.type.rowSubtitle.copy(
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (selected) colors.accent else colors.textSecondary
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
    val colors = ElaraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconPill(icon)
        Spacer(modifier = Modifier.width(12.dp))
        SettingLabels(
            title = title,
            description = description,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = ElaraIcons.ChevronRight,
            contentDescription = null,
            tint = colors.chevron,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun DividerLine() {
    ElaraDivider(startInset = 66.dp)
}

@Composable
private fun UpdateCard(viewModel: MainViewModel) {
    val colors = ElaraTheme.colors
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
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconPill(Icons.Default.SystemUpdate)
                Spacer(modifier = Modifier.width(12.dp))
                SettingLabels(
                    title = "App updates",
                    description = "Elara ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = updateStatusText(current),
                style = ElaraTheme.type.rowSubtitle,
                color = if (current is UpdateState.Failed) colors.error else colors.textSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            enabled = checkEnabled,
                            role = Role.Button,
                            onClick = { viewModel.checkForUpdates(force = true) }
                        )
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Check now",
                        style = ElaraTheme.type.action,
                        color = if (checkEnabled) colors.accent else colors.textDisabled,
                        maxLines = 1
                    )
                }
                if (current is UpdateState.ReadyToInstall) {
                    Spacer(modifier = Modifier.width(8.dp))
                    ElaraPill(
                        text = "Install",
                        onClick = { UpdateInstaller.install(context, current.apkPath) }
                    )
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
