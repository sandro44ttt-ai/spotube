package org.spotube.spotube.modules.settings.sections

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.composables.MillenniumSegmentedButton
import org.spotube.millennium.composables.MillenniumSegmentedButtonDefaults
import org.spotube.millennium.composables.MillenniumSegmentedButtonRow
import org.spotube.spotube.modules.settings.SettingsViewModel
import org.spotube.spotube.modules.settings.Theme
import org.spotube.spotube.modules.settings.UserSettings
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.settings_theme_dark
import spotube.composeapp.generated.resources.settings_theme_light
import spotube.composeapp.generated.resources.settings_theme_system

@Composable
internal fun ThemeModeCard(settings: UserSettings, settingsViewModel: SettingsViewModel) {
    MillenniumSegmentedButtonRow(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
        Theme.entries.forEachIndexed { index, theme ->
            MillenniumSegmentedButton(
                selected = settings.theme == theme,
                onClick = { settingsViewModel.updateSettings { copy(theme = theme) } },
                shape = MillenniumSegmentedButtonDefaults.itemShape(index, Theme.entries.size),
            ) {
                Text(themeModeDisplayLabel(theme))
            }
        }
    }
}

@Composable
private fun themeModeDisplayLabel(theme: Theme): String = when (theme) {
    Theme.LIGHT -> stringResource(Res.string.settings_theme_light)
    Theme.DARK -> stringResource(Res.string.settings_theme_dark)
    Theme.SYSTEM -> stringResource(Res.string.settings_theme_system)
}
