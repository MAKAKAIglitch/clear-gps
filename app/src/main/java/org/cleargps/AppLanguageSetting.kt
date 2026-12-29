package org.cleargps

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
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
        Box {
            OutlinedButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.fillMaxWidth()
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
