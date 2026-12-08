/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.modules.shell


import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import androidx.compose.ui.graphics.lerp
import org.spotube.spotube.core.ui.media.rememberDominantColor
import com.composeunstyled.Text
import org.spotube.millennium.composables.MillenniumIcon
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.ui.component.spotify.SpotifyTokens
import org.spotube.spotube.modules.saved_tracks.SavedTracksViewModel
import org.spotube.spotube.modules.saved_tracks.SAVED_TRACKS_COLLECTION_ID
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxMusic
import org.jetbrains.compose.resources.stringResource
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.player_play_content_description
import spotube.composeapp.generated.resources.player_pause_content_description
import spotube.composeapp.generated.resources.player_nothing_playing
import spotube.composeapp.generated.resources.player_lyrics
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.ui.component.spotify.SpotifyBufferingIndicator
import org.spotube.spotube.core.ui.theming.AppTheme

/**
 * Spotify 9.2 floating mini player.
 * `floating_now_playing_bar_content_size`: 56dp tall pill, 8dp radius, gray_15 (#282828) fill,
 * 8dp side/bottom margin, 8dp content padding, 40dp artwork, 2dp progress line
 * pinned to the bottom edge (now_playing_bar.xml).
 */
internal val FloatingPlayerContentHeight = 56.dp

val LocalPlayerExpand = staticCompositionLocalOf<() -> Unit> { {} }

// The floating player on small screens that appears above the floating AppBottombar
//
// on left the album art, song title, artists grouped together
// on right the playback controls
// top border is actually the progress bar (2dp, accent color)
// users can skip to next or previous track by swiping left or right on the player
//
// the player can be expanded to the full screen by swiping up on the player, and can be collapsed
// back to the floating player by swiping down on the player
@Composable
fun AppFloatingPlayer(
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onExpandLyrics: () -> Unit = {},
    audioPlayer: AudioPlayerInterface = koinInject(),
    audioPlayerQueue: AudioPlayerQueue = koinInject(),
    savedTracksViewModel: SavedTracksViewModel = koinViewModel<SavedTracksViewModel>(
        key = SAVED_TRACKS_COLLECTION_ID,
        parameters = { parametersOf() }
    )
) {
    val playerUiState = rememberPlayerUiState(audioPlayer, audioPlayerQueue)
    val onExpandPlayer = LocalPlayerExpand.current
    val scope = rememberCoroutineScope()
    val albumArtModifier =
        rememberSharedAlbumArtModifier(sharedTransitionScope, animatedVisibilityScope)

    fun onPlayPause() {
        scope.launch {
            if (playerUiState.isPlaying) {
                audioPlayer.pause()
            } else {
                audioPlayer.play()
            }
        }
    }

    FloatingPlayerContent(
        playerUiState = playerUiState,
        modifier = modifier,
        albumArtModifier = albumArtModifier,
        onPlayPause = ::onPlayPause,
        onExpandLyrics = onExpandLyrics,
        onExpandPlayer = onExpandPlayer,
        heartButton = {
            PlayerHeartButton(
                audioPlayerQueue = audioPlayerQueue,
                savedTracksViewModel = savedTracksViewModel,
                style = PlayerSaveButtonStyle.MiniPlus
            )
        }
    )
}

@Composable
internal fun FloatingPlayerContent(
    playerUiState: PlayerUiState,
    modifier: Modifier = Modifier,
    albumArtModifier: Modifier = Modifier,
    onPlayPause: () -> Unit,
    onExpandLyrics: () -> Unit = {},
    onExpandPlayer: () -> Unit = {},
    heartButton: @Composable () -> Unit
) {
    val coverModel = playerUiState.coverModel
    val coverPainter = rememberAsyncImagePainter(model = coverModel)
    val coverDominant = rememberDominantColor(
        (coverPainter.state as? AsyncImagePainter.State.Success)?.result?.image
    )
    val barColor = lerp(SpotifyTokens.Bar, coverDominant ?: SpotifyTokens.Bar, 0.65f)

    // Spotify only shows the now-playing bar while something is queued.
    val stopped = playerUiState.playerState == PlayerState.IDLE ||
        playerUiState.playerState == PlayerState.COMPLETED ||
        (playerUiState.playerState == PlayerState.PAUSED && playerUiState.position.inWholeMilliseconds == 0L)
    if (playerUiState.queue.isEmpty() || stopped) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(FloatingPlayerContentHeight)
            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
            .clickable(onClick = onExpandPlayer)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
                .background(barColor)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .clickable(onClick = onExpandPlayer),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .then(albumArtModifier)
                            .clip(RoundedCornerShape(4.dp))
                            .background(SpotifyTokens.Highlight),
                        contentAlignment = Alignment.Center
                    ) {
                        if (coverModel != null) androidx.compose.foundation.Image(
                            painter = coverPainter,
                            contentDescription = playerUiState.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        else MillenniumIcon(
                            Iconsax.IconsaxMusic, contentDescription = null,
                            tint = SpotifyTokens.Muted, modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp, end = 4.dp)
                    ) {
                        Text(
                            text = if (playerUiState.queue.isEmpty()) stringResource(Res.string.player_nothing_playing) else playerUiState.title,
                            style = AppTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (playerUiState.queue.isNotEmpty()) Text(
                            text = playerUiState.artists,
                            style = AppTheme.typography.labelSmall.copy(
                                color = SpotifyTokens.Muted,
                                fontSize = 11.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable(onClick = onExpandLyrics),
                        contentAlignment = Alignment.Center
                    ) {
                        MillenniumIcon(
                            imageVector = Iconsax.SpotifyLyrics,
                            contentDescription = stringResource(Res.string.player_lyrics),
                            modifier = Modifier.size(24.dp),
                            tint = Color.White
                        )
                    }
                    heartButton()
                    // Spotify mini player uses a plain white play/pause glyph (no green circle).
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        if (playerUiState.playerState == PlayerState.BUFFERING) {
                            SpotifyBufferingIndicator(size = 20.dp)
                        } else {
                            MillenniumIcon(
                                imageVector = if (playerUiState.isPlaying) Iconsax.SpotifyPause else Iconsax.SpotifyPlay,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = Color.White
                            )
                        }
                    }
                }

                // 2dp progress line welded to the bottom edge of the pill.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color(0x33FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(playerUiState.progress.coerceIn(0f, 1f))
                            .height(2.dp)
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun rememberSharedAlbumArtModifier(
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
): Modifier {
    if (sharedTransitionScope == null || animatedVisibilityScope == null) return Modifier

    with(sharedTransitionScope) {
        return Modifier.sharedElement(
            sharedContentState = rememberSharedContentState(key = "player_album_art"),
            animatedVisibilityScope = animatedVisibilityScope
        )
    }
}
