package org.cleargps

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat

private val appLanguageOptions = listOf(
    "" to R.string.language_system_default,
    "en" to R.string.language_english,
    "ru" to R.string.language_russian,
    "fi" to R.string.language_finnish,
    "lt" to R.string.language_lithuanian,
    "lv" to R.string.language_latvian,
    "ro" to R.string.language_romanian,
    "uk" to R.string.language_ukrainian,
    "be" to R.string.language_belarusian,
    "pl" to R.string.language_polish,
    "et" to R.string.language_estonian,
    "kk" to R.string.language_kazakh
)

@Composable
internal fun AppLanguageSetting() {
    val languageCode = AppCompatDelegate.getApplicationLocales()
        .toLanguageTags()
        .substringBefore(',')
        .substringBefore('-')
        .lowercase()
    val selectedLanguage = when (languageCode) {
        "" -> R.string.language_system_default
        "en" -> R.string.language_english
        "ru" -> R.string.language_russian
        "fi" -> R.string.language_finnish
        "lt" -> R.string.language_lithuanian
        "lv" -> R.string.language_latvian
        "ro" -> R.string.language_romanian
        "uk" -> R.string.language_ukrainian
        "be" -> R.string.language_belarusian
        "pl" -> R.string.language_polish
        "et" -> R.string.language_estonian
        "kk" -> R.string.language_kazakh
        else -> R.string.language_english
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    stringResource(R.string.language_setting_title),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    stringResource(R.string.language_setting_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                OutlinedButton(
                    onClick = { menuExpanded = true },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(selectedLanguage))
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    appLanguageOptions.forEach { (tag, labelResource) ->
                        DropdownMenuItem(
                            text = { Text(stringResource(labelResource)) },
                            onClick = {
                                menuExpanded = false
                                val locales = if (tag.isEmpty()) {
                                    LocaleListCompat.getEmptyLocaleList()
                                } else {
                                    LocaleListCompat.forLanguageTags(tag)
                                }
                                AppCompatDelegate.setApplicationLocales(locales)
                            }
                        )
                    }
                }
            }
        }
    }
}
