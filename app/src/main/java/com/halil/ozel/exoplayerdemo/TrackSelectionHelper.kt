package com.halil.ozel.exoplayerdemo

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class TrackSelectionHelper(
    private val context: Context,
    private val playerProvider: () -> Player?,
) {

    fun showVideoTracks() {
        showTracks(
            trackType = C.TRACK_TYPE_VIDEO,
            titleRes = R.string.video_track_title,
            includeAuto = true,
            includeDisable = false,
        )
    }

    fun showAudioTracks() {
        showTracks(
            trackType = C.TRACK_TYPE_AUDIO,
            titleRes = R.string.audio_track_title,
            includeAuto = true,
            includeDisable = true,
        )
    }

    fun showTextTracks() {
        showTracks(
            trackType = C.TRACK_TYPE_TEXT,
            titleRes = R.string.text_track_title,
            includeAuto = false,
            includeDisable = true,
        )
    }

    private fun showTracks(
        trackType: @C.TrackType Int,
        titleRes: Int,
        includeAuto: Boolean,
        includeDisable: Boolean,
    ) {
        val player = playerProvider() ?: return
        val labels = mutableListOf<String>()
        val actions = mutableListOf<() -> Unit>()

        val parameters = player.trackSelectionParameters
        val disabled = trackType in parameters.disabledTrackTypes
        // An adaptive selection has many tracks. Only a track that was picked by hand gets the check mark.
        val picked = parameters.overrides.values.firstOrNull { it.type == trackType }

        if (includeAuto) {
            labels += marked(context.getString(R.string.track_auto), !disabled && picked == null)
            actions += {
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .clearOverridesOfType(trackType)
                    .setTrackTypeDisabled(trackType, false)
                    .build()
            }
        }
        if (includeDisable) {
            labels += marked(context.getString(R.string.track_disable), disabled)
            actions += {
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .clearOverridesOfType(trackType)
                    .setTrackTypeDisabled(trackType, true)
                    .build()
            }
        }

        player.currentTracks.groups
            .filter { it.type == trackType }
            .forEach { group ->
                for (index in 0 until group.length) {
                    if (!group.isTrackSupported(index)) {
                        continue
                    }
                    val format = group.getTrackFormat(index)
                    labels += marked(
                        formatLabel(trackType, format),
                        // Without an "auto" entry the check mark shows what the player chose.
                        if (includeAuto) {
                            picked?.mediaTrackGroup == group.mediaTrackGroup && index in picked.trackIndices
                        } else {
                            group.isTrackSelected(index)
                        },
                    )
                    val mediaTrackGroup = group.mediaTrackGroup
                    actions += {
                        player.trackSelectionParameters = player.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(trackType, false)
                            .setOverrideForType(TrackSelectionOverride(mediaTrackGroup, index))
                            .build()
                    }
                }
            }

        if (labels.isEmpty()) {
            MaterialAlertDialogBuilder(context)
                .setMessage(R.string.tracks_unavailable)
                .setPositiveButton(android.R.string.ok, null)
                .show()
            return
        }

        MaterialAlertDialogBuilder(context)
            .setTitle(titleRes)
            .setItems(labels.toTypedArray()) { _, which -> actions[which].invoke() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    @OptIn(UnstableApi::class)
    private fun formatLabel(
        trackType: @C.TrackType Int,
        format: Format,
    ): String {
        return when (trackType) {
            C.TRACK_TYPE_VIDEO -> {
                val height = if (format.height != Format.NO_VALUE) {
                    "${format.height}p"
                } else {
                    context.getString(R.string.track_unknown)
                }
                val bitrate = if (format.bitrate != Format.NO_VALUE) {
                    " • ${format.bitrate / 1000} kbps"
                } else {
                    ""
                }
                height + bitrate
            }
            C.TRACK_TYPE_AUDIO -> {
                val language = format.label ?: format.language
                    ?: context.getString(R.string.track_unknown)
                val channels = if (format.channelCount != Format.NO_VALUE) {
                    " • ${format.channelCount}ch"
                } else {
                    ""
                }
                language + channels
            }
            else -> format.label ?: format.language ?: context.getString(R.string.track_unknown)
        }
    }

    private fun marked(label: String, selected: Boolean): String =
        if (selected) context.getString(R.string.track_selected, label) else label
}
