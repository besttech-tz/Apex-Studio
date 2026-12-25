package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.WorkoutAudioCoachMode
import com.example.system.TacticalAudioHaptics
import com.example.system.WorkoutMusicEngine
import com.example.system.WorkoutMusicTrack
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.OnInvertedInk
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.TabularNumbersStyle
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate

private val SheetTitleDark: Color get() = TextPrimarySlate

/**
 * Workout Music Bottom Sheet + Playing Queue with Zero-Permission Audio Import.
 * Uses Android's Storage Access Framework (ActivityResultContracts.OpenDocument for audio files)
 * so NO storage/media runtime permissions are needed (100% Google Play Policy compliant).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutMusicPlayerSheet(
    audioCoachMode: WorkoutAudioCoachMode,
    onSelectAudioCoachMode: (WorkoutAudioCoachMode) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val musicState by WorkoutMusicEngine.state.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showQueueView by rememberSaveable { mutableStateOf(false) }

    val audioImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            if (!audioCoachMode.musicEnabled) {
                onSelectAudioCoachMode(
                    if (audioCoachMode.voiceEnabled) WorkoutAudioCoachMode.BOTH_ACTIVE
                    else WorkoutAudioCoachMode.MUSIC_ONLY
                )
            }
            WorkoutMusicEngine.importAndPlayTrack(context, uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhiteCard,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.testTag("sheet_workout_music")
    ) {
        if (showQueueView) {
            // =================================================================
            // PLAYING QUEUE SUB-VIEW (Built-in tracks + Imported Device Tracks)
            // =================================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { showQueueView = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to player",
                                tint = SheetTitleDark
                            )
                        }
                        Text(
                            text = "Playing Queue",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = SheetTitleDark
                        )
                    }

                    Surface(
                        onClick = { audioImportLauncher.launch(arrayOf("audio/*")) },
                        shape = RoundedCornerShape(999.dp),
                        color = SheetTitleDark,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_import_local_audio")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Import audio",
                                tint = OnInvertedInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Import",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OnInvertedInk
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "BUILT-IN WORKOUT SOUNDTRACKS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondarySlate,
                        letterSpacing = 0.5.sp
                    )

                    WorkoutMusicTrack.entries.forEach { track ->
                        val isActive = musicState.activeImportedUri == null && musicState.selectedTrack == track
                        Surface(
                            onClick = {
                                if (!audioCoachMode.musicEnabled) {
                                    onSelectAudioCoachMode(
                                        if (audioCoachMode.voiceEnabled) WorkoutAudioCoachMode.BOTH_ACTIVE
                                        else WorkoutAudioCoachMode.MUSIC_ONLY
                                    )
                                }
                                WorkoutMusicEngine.selectTrack(track, autoPlay = true)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = InnerFrameSurface,
                            border = BorderStroke(
                                if (isActive) 1.5.dp else 1.dp,
                                if (isActive) SheetTitleDark else CardBorderLight
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isActive) SheetTitleDark else NeutralToggleTrack)
                                ) {
                                    Icon(
                                        imageVector = if (isActive && musicState.isPlaying) Icons.Default.GraphicEq else Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = if (isActive) OnInvertedInk else SheetTitleDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SheetTitleDark
                                    )
                                    Text(
                                        text = track.vibeSubtitle,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = TextSecondarySlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isActive) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Playing",
                                        tint = SheetTitleDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (musicState.importedTracks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "MY IMPORTED TRACKS (${musicState.importedTracks.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondarySlate,
                            letterSpacing = 0.5.sp
                        )

                        musicState.importedTracks.forEach { imported ->
                            val isActive = musicState.activeImportedUri == imported.uriString
                            Surface(
                                onClick = {
                                    if (!audioCoachMode.musicEnabled) {
                                        onSelectAudioCoachMode(
                                            if (audioCoachMode.voiceEnabled) WorkoutAudioCoachMode.BOTH_ACTIVE
                                            else WorkoutAudioCoachMode.MUSIC_ONLY
                                        )
                                    }
                                    WorkoutMusicEngine.selectImportedTrack(context, imported, autoPlay = true)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = InnerFrameSurface,
                                border = BorderStroke(
                                    if (isActive) 1.5.dp else 1.dp,
                                    if (isActive) SheetTitleDark else CardBorderLight
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isActive) SheetTitleDark else NeutralToggleTrack)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = if (isActive) OnInvertedInk else SheetTitleDark,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = imported.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SheetTitleDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = imported.subtitle,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = TextSecondarySlate
                                        )
                                    }
                                    IconButton(
                                        onClick = { WorkoutMusicEngine.removeImportedTrack(imported.uriString) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Remove imported track",
                                            tint = TextSecondarySlate,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = InnerFrameSurface,
                            border = BorderStroke(1.dp, CardBorderLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Text(
                                text = "Tap Import above to add MP3/M4A audio files from your phone — no extra permissions required.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = TextSecondarySlate,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryActionBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_music_queue_done")
                ) {
                    Text(
                        text = "DONE",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        } else {
            // =================================================================
            // MAIN MUSIC PLAYER VIEW
            // =================================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header: Music + Toggle Switch + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Music",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = SheetTitleDark
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Switch(
                            checked = audioCoachMode.musicEnabled,
                            onCheckedChange = { enabled ->
                                val nextMode = when {
                                    enabled && audioCoachMode.voiceEnabled -> WorkoutAudioCoachMode.BOTH_ACTIVE
                                    enabled && !audioCoachMode.voiceEnabled -> WorkoutAudioCoachMode.MUSIC_ONLY
                                    !enabled && audioCoachMode.voiceEnabled -> WorkoutAudioCoachMode.VOICE_ONLY
                                    else -> WorkoutAudioCoachMode.MUTED
                                }
                                onSelectAudioCoachMode(nextMode)
                                WorkoutMusicEngine.setMusicAllowed(enabled)
                                if (enabled && !musicState.isPlaying) {
                                    WorkoutMusicEngine.togglePlayPause(context)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnInvertedInk,
                                checkedTrackColor = SheetTitleDark,
                                uncheckedThumbColor = PureWhiteCard,
                                uncheckedTrackColor = NeutralToggleTrack
                            ),
                            modifier = Modifier.testTag("switch_music_enabled")
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close music player",
                                tint = SheetTitleDark
                            )
                        }
                    }
                }

                // Track Artwork + Title Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                                )
                            )
                    ) {
                        Icon(
                            imageVector = if (musicState.isPlaying) Icons.Default.GraphicEq else Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = musicState.activeTrackTitle,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = SheetTitleDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = musicState.activeTrackSubtitle,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextSecondarySlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Transport Controls: Loop | Prev | Play/Pause | Next | Queue
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(
                        onClick = { WorkoutMusicEngine.toggleLoop() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_music_loop")
                    ) {
                        Icon(
                            imageVector = if (musicState.loopTrack) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            contentDescription = "Toggle loop",
                            tint = if (musicState.loopTrack) SheetTitleDark else TextSecondarySlate,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = { WorkoutMusicEngine.previousTrack(context) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_music_prev")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = SheetTitleDark,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Surface(
                        onClick = {
                            if (!audioCoachMode.musicEnabled) {
                                onSelectAudioCoachMode(
                                    if (audioCoachMode.voiceEnabled) WorkoutAudioCoachMode.BOTH_ACTIVE
                                    else WorkoutAudioCoachMode.MUSIC_ONLY
                                )
                            }
                            WorkoutMusicEngine.togglePlayPause(context)
                        },
                        shape = CircleShape,
                        color = SheetTitleDark,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("btn_music_play_pause")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (musicState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (musicState.isPlaying) "Pause music" else "Play music",
                                tint = OnInvertedInk,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { WorkoutMusicEngine.nextTrack(context) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_music_next")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next track",
                            tint = SheetTitleDark,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    IconButton(
                        onClick = { showQueueView = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_open_music_queue")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = "Playing queue and import",
                            tint = SheetTitleDark,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Live Volume Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                        contentDescription = null,
                        tint = TextSecondarySlate,
                        modifier = Modifier.size(20.dp)
                    )
                    Slider(
                        value = musicState.volume,
                        onValueChange = { WorkoutMusicEngine.setVolume(it) },
                        colors = SliderDefaults.colors(
                            thumbColor = SheetTitleDark,
                            activeTrackColor = SheetTitleDark,
                            inactiveTrackColor = NeutralToggleTrack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("slider_music_volume")
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = SheetTitleDark,
                        modifier = Modifier.size(20.dp)
                    )
                }

                HorizontalDivider(color = CardBorderLight)

                // External Music App Handoff Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { WorkoutMusicEngine.openPhoneMusicApp(context) }
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Stream audio from other apps",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = SheetTitleDark
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = TextSecondarySlate
                    )
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryActionBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_music_sheet_done")
                ) {
                    Text(
                        text = "DONE",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }
    }
}

/**
 * In-Workout Settings Sheet:
 * - Embedded Music Mini-Player (tap to jump to full Music + Queue sheet)
 * - Sound options > sub-view (Mute, Voice guide, Coach tips, Voice volume, Sound effect, SFX volume)
 * - Reps / Time Execution Mode live toggle
 * - Rest timer selector (15s / 25s / 45s / 60s / 90s)
 * - Prep timer selector (5s / 10s / 15s)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutSettingsSheet(
    audioCoachMode: WorkoutAudioCoachMode,
    onSelectAudioCoachMode: (WorkoutAudioCoachMode) -> Unit,
    isTimedModeActive: Boolean,
    onSelectTimedMode: (Boolean) -> Unit,
    restTimerSeconds: Int,
    onSelectRestTimerSeconds: (Int) -> Unit,
    prepTimerSeconds: Int,
    onSelectPrepTimerSeconds: (Int) -> Unit,
    onOpenFullMusicSheet: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val musicState by WorkoutMusicEngine.state.collectAsState()
    val soundSettings by TacticalAudioHaptics.soundSettings.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSoundOptionsSubView by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhiteCard,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.testTag("sheet_workout_settings")
    ) {
        if (showSoundOptionsSubView) {
            // =================================================================
            // SOUND OPTIONS SUB-VIEW
            // =================================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { showSoundOptionsSubView = false },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to workout settings",
                            tint = SheetTitleDark
                        )
                    }
                    Text(
                        text = "Sound options",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = SheetTitleDark
                    )
                }

                // Mute Master Switch
                SoundSettingToggleRow(
                    title = "Mute",
                    subtitle = "Silence voice guide and countdown ticks",
                    checked = soundSettings.isMuted,
                    onCheckedChange = { muted ->
                        TacticalAudioHaptics.setMasterMuted(muted)
                        if (muted) {
                            onSelectAudioCoachMode(
                                if (audioCoachMode.musicEnabled) WorkoutAudioCoachMode.MUSIC_ONLY
                                else WorkoutAudioCoachMode.MUTED
                            )
                        } else {
                            onSelectAudioCoachMode(
                                if (audioCoachMode.musicEnabled) WorkoutAudioCoachMode.BOTH_ACTIVE
                                else WorkoutAudioCoachMode.VOICE_ONLY
                            )
                        }
                    },
                    modifier = Modifier.testTag("switch_sound_mute")
                )

                HorizontalDivider(color = CardBorderLight)

                // Voice Guide
                SoundSettingToggleRow(
                    title = "Voice guide",
                    subtitle = "Spoken rep counts, next exercise, and milestones",
                    checked = soundSettings.voiceGuideEnabled && !soundSettings.isMuted,
                    onCheckedChange = { enabled ->
                        TacticalAudioHaptics.setVoiceGuideEnabled(enabled)
                        val nextMode = when {
                            enabled && audioCoachMode.musicEnabled -> WorkoutAudioCoachMode.BOTH_ACTIVE
                            enabled && !audioCoachMode.musicEnabled -> WorkoutAudioCoachMode.VOICE_ONLY
                            !enabled && audioCoachMode.musicEnabled -> WorkoutAudioCoachMode.MUSIC_ONLY
                            else -> WorkoutAudioCoachMode.MUTED
                        }
                        onSelectAudioCoachMode(nextMode)
                    },
                    modifier = Modifier.testTag("switch_voice_guide")
                )

                // Coach Tips
                SoundSettingToggleRow(
                    title = "Coach tips",
                    subtitle = "Live breathing & posture coaching cues mid-set",
                    checked = soundSettings.coachTipsEnabled && !soundSettings.isMuted,
                    onCheckedChange = { TacticalAudioHaptics.setCoachTipsEnabled(it) },
                    modifier = Modifier.testTag("switch_coach_tips")
                )

                // Voice Volume Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Voice volume",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondarySlate
                    )
                    Slider(
                        value = soundSettings.voiceVolume,
                        onValueChange = { TacticalAudioHaptics.setVoiceVolume(it) },
                        colors = SliderDefaults.colors(
                            thumbColor = SheetTitleDark,
                            activeTrackColor = SheetTitleDark,
                            inactiveTrackColor = NeutralToggleTrack
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = CardBorderLight)

                // Sound Effects
                SoundSettingToggleRow(
                    title = "Timer ticks",
                    subtitle = "Subtle 3-2-1 countdown ticks & rest finish cue",
                    checked = soundSettings.soundEffectsEnabled && !soundSettings.isMuted,
                    onCheckedChange = { TacticalAudioHaptics.setSoundEffectsEnabled(it) },
                    modifier = Modifier.testTag("switch_sound_effects")
                )

                // SFX Volume Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Effect volume",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondarySlate
                    )
                    Slider(
                        value = soundSettings.sfxVolume,
                        onValueChange = { TacticalAudioHaptics.setSfxVolume(it) },
                        colors = SliderDefaults.colors(
                            thumbColor = SheetTitleDark,
                            activeTrackColor = SheetTitleDark,
                            inactiveTrackColor = NeutralToggleTrack
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryActionBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "DONE",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        } else {
            // =================================================================
            // MAIN WORKOUT SETTINGS VIEW
            // =================================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Workout Settings",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = SheetTitleDark
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close settings",
                            tint = SheetTitleDark
                        )
                    }
                }

                // Full Embedded Music Card (Toggle, Transport, Queue, Volume Slider, External Stream)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Music",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SheetTitleDark
                            )
                            Switch(
                                checked = audioCoachMode.musicEnabled,
                                onCheckedChange = { enabled ->
                                    val nextMode = when {
                                        enabled && audioCoachMode.voiceEnabled -> WorkoutAudioCoachMode.BOTH_ACTIVE
                                        enabled && !audioCoachMode.voiceEnabled -> WorkoutAudioCoachMode.MUSIC_ONLY
                                        !enabled && audioCoachMode.voiceEnabled -> WorkoutAudioCoachMode.VOICE_ONLY
                                        else -> WorkoutAudioCoachMode.MUTED
                                    }
                                    onSelectAudioCoachMode(nextMode)
                                    WorkoutMusicEngine.setMusicAllowed(enabled)
                                    if (enabled && !musicState.isPlaying) {
                                        WorkoutMusicEngine.togglePlayPause(context)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = OnInvertedInk,
                                    checkedTrackColor = SheetTitleDark,
                                    uncheckedThumbColor = PureWhiteCard,
                                    uncheckedTrackColor = NeutralToggleTrack
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                                        )
                                    )
                            ) {
                                Icon(
                                    imageVector = if (musicState.isPlaying) Icons.Default.GraphicEq else Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = musicState.activeTrackTitle,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SheetTitleDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = musicState.activeTrackSubtitle,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = TextSecondarySlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(
                                onClick = { WorkoutMusicEngine.toggleLoop() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (musicState.loopTrack) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                    contentDescription = "Loop",
                                    tint = if (musicState.loopTrack) SheetTitleDark else TextSecondarySlate,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { WorkoutMusicEngine.previousTrack(context) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = SheetTitleDark,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    if (!audioCoachMode.musicEnabled) {
                                        onSelectAudioCoachMode(
                                            if (audioCoachMode.voiceEnabled) WorkoutAudioCoachMode.BOTH_ACTIVE
                                            else WorkoutAudioCoachMode.MUSIC_ONLY
                                        )
                                    }
                                    WorkoutMusicEngine.togglePlayPause(context)
                                },
                                shape = CircleShape,
                                color = SheetTitleDark,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (musicState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play or pause",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { WorkoutMusicEngine.nextTrack(context) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Next",
                                    tint = SheetTitleDark,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            IconButton(
                                onClick = onOpenFullMusicSheet,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                    contentDescription = "Playing queue & import",
                                    tint = SheetTitleDark,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                                contentDescription = null,
                                tint = TextSecondarySlate,
                                modifier = Modifier.size(18.dp)
                            )
                            Slider(
                                value = musicState.volume,
                                onValueChange = { WorkoutMusicEngine.setVolume(it) },
                                colors = SliderDefaults.colors(
                                    thumbColor = SheetTitleDark,
                                    activeTrackColor = SheetTitleDark,
                                    inactiveTrackColor = NeutralToggleTrack
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = SheetTitleDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { WorkoutMusicEngine.openPhoneMusicApp(context) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Stream audio from other apps",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondarySlate
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = TextSecondarySlate,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Sound Options Row -> navigates to sub-view
                Surface(
                    onClick = { showSoundOptionsSubView = true },
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("row_sound_options")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sound options",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SheetTitleDark
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val summary = when {
                                soundSettings.isMuted -> "Muted"
                                soundSettings.voiceGuideEnabled && soundSettings.soundEffectsEnabled -> "Voice + SFX"
                                soundSettings.voiceGuideEnabled -> "Voice only"
                                soundSettings.soundEffectsEnabled -> "SFX only"
                                else -> "Off"
                            }
                            Text(
                                text = summary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondarySlate
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = TextSecondarySlate
                            )
                        }
                    }
                }

                // Execution Mode Row: Reps <-> Time
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhiteCard,
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("row_reps_time_mode")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Exercise counter mode",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SheetTitleDark
                            )
                            Text(
                                text = "Switch between guided reps or timed clock",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = TextSecondarySlate
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ModePillChip(
                                label = "Reps",
                                selected = !isTimedModeActive,
                                onClick = { onSelectTimedMode(false) }
                            )
                            ModePillChip(
                                label = "Time",
                                selected = isTimedModeActive,
                                onClick = { onSelectTimedMode(true) }
                            )
                        }
                    }
                }

                // Rest Timer Selector
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("row_rest_timer_setting")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rest timer",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SheetTitleDark
                        )
                        Text(
                            text = "$restTimerSeconds secs",
                            style = TabularNumbersStyle,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = SheetTitleDark
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 25, 45, 60, 90).forEach { sec ->
                            val isSelected = restTimerSeconds == sec
                            Surface(
                                onClick = { onSelectRestTimerSeconds(sec) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) SheetTitleDark else NeutralToggleTrack,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${sec}s",
                                        style = TabularNumbersStyle,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) OnInvertedInk else SheetTitleDark
                                    )
                                }
                            }
                        }
                    }
                }

                // Prep Timer Selector ("READY TO GO!" countdown)
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("row_prep_timer_setting")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Prep timer",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SheetTitleDark
                        )
                        Text(
                            text = "$prepTimerSeconds secs",
                            style = TabularNumbersStyle,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = SheetTitleDark
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15).forEach { sec ->
                            val isSelected = prepTimerSeconds == sec
                            Surface(
                                onClick = { onSelectPrepTimerSeconds(sec) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) SheetTitleDark else NeutralToggleTrack,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${sec}s",
                                        style = TabularNumbersStyle,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) OnInvertedInk else SheetTitleDark
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryActionBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_workout_settings_done")
                ) {
                    Text(
                        text = "DONE",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ModePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) SheetTitleDark else NeutralToggleTrack,
        modifier = Modifier.defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) OnInvertedInk else SheetTitleDark
            )
        }
    }
}

@Composable
private fun SoundSettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = SheetTitleDark
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = TextSecondarySlate
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SheetTitleDark,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFCBD5E1)
            )
        )
    }
}
