package com.hc05.companion

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hc05.companion.core.designsystem.HcTheme
import com.hc05.companion.core.localization.ProvideHcLocalization
import com.hc05.companion.core.model.ThemePreference
import com.hc05.companion.ui.navigation.Hc05Root

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val container = (application as Hc05Application).container

        setContent {
            val currentLanguage by container.languageManager.currentLanguage.collectAsStateWithLifecycle()
            val themePreference by container.themePreferences.themePreference.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (themePreference) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            SideEffect {
                val style = if (useDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = style,
                    navigationBarStyle = style
                )
            }

            ProvideHcLocalization(language = currentLanguage) {
                HcTheme(darkTheme = useDarkTheme) {
                    Hc05Root(container = container)
                }
            }
        }
    }
}
