package dev.anilbeesetti.nextplayer.feature.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.anilbeesetti.nextplayer.core.model.PlayerPreferences
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.core.ui.components.PreferenceSlider
import dev.anilbeesetti.nextplayer.core.ui.components.tvFocusRing

@Composable
fun BoxScope.PictureSettingsView(
    modifier: Modifier = Modifier,
    show: Boolean,
    preferences: PlayerPreferences,
    onPictureChange: (saturation: Int, contrast: Int, brightness: Int, hue: Int) -> Unit,
) {
    OverlayView(
        modifier = modifier,
        show = show,
        title = stringResource(R.string.picture_section),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(state = rememberScrollState())
                .padding(bottom = 24.dp)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PicturePreset.entries.forEach { preset ->
                    FilledTonalButton(
                        modifier = Modifier.tvFocusRing(),
                        onClick = {
                            onPictureChange(
                                preset.saturation,
                                preset.contrast,
                                preset.brightness,
                                preset.hue,
                            )
                        },
                    ) {
                        Text(text = stringResource(preset.titleRes))
                    }
                }
            }
            PreferenceSlider(
                title = stringResource(R.string.picture_saturation),
                description = preferences.pictureSaturation.toString(),
                value = preferences.pictureSaturation.toFloat(),
                valueRange = -100f..100f,
                onValueChange = {
                    onPictureChange(
                        it.toInt(),
                        preferences.pictureContrast,
                        preferences.pictureBrightness,
                        preferences.pictureHue,
                    )
                },
                isFirstItem = true,
            )
            PreferenceSlider(
                title = stringResource(R.string.picture_contrast),
                description = preferences.pictureContrast.toString(),
                value = preferences.pictureContrast.toFloat(),
                valueRange = -100f..100f,
                onValueChange = {
                    onPictureChange(
                        preferences.pictureSaturation,
                        it.toInt(),
                        preferences.pictureBrightness,
                        preferences.pictureHue,
                    )
                },
            )
            PreferenceSlider(
                title = stringResource(R.string.picture_brightness),
                description = preferences.pictureBrightness.toString(),
                value = preferences.pictureBrightness.toFloat(),
                valueRange = -100f..100f,
                onValueChange = {
                    onPictureChange(
                        preferences.pictureSaturation,
                        preferences.pictureContrast,
                        it.toInt(),
                        preferences.pictureHue,
                    )
                },
            )
            PreferenceSlider(
                title = stringResource(R.string.picture_hue),
                description = preferences.pictureHue.toString(),
                value = preferences.pictureHue.toFloat(),
                valueRange = -180f..180f,
                onValueChange = {
                    onPictureChange(
                        preferences.pictureSaturation,
                        preferences.pictureContrast,
                        preferences.pictureBrightness,
                        it.toInt(),
                    )
                },
                isLastItem = true,
            )
        }
    }
}

private enum class PicturePreset(
    val titleRes: Int,
    val saturation: Int,
    val contrast: Int,
    val brightness: Int,
    val hue: Int,
) {
    STANDARD(
        R.string.picture_preset_standard,
        0,
        0,
        0,
        0,
    ),
    CINEMA(
        R.string.picture_preset_cinema,
        10,
        8,
        -4,
        0,
    ),
    VIVID(
        R.string.picture_preset_vivid,
        25,
        15,
        5,
        0,
    ),
    NIGHT(
        R.string.picture_preset_night,
        -5,
        -10,
        -18,
        0,
    ),
}
