package com.hc05.companion.core.localization

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.hc05.companion.core.model.AppLanguage
import java.util.Locale

val LocalAppLanguage = compositionLocalOf { AppLanguage.ENGLISH }
val LocalLocalizedContext = compositionLocalOf<Context> {
    error("LocalLocalizedContext must be provided inside ProvideHcLocalization")
}

@Composable
fun ProvideHcLocalization(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val localizedContext = remember(baseContext, language) {
        val locale = Locale.forLanguageTag(language.code)
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        baseContext.createConfigurationContext(config)
    }

    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalLocalizedContext provides localizedContext,
        content = content
    )
}

@Composable
@ReadOnlyComposable
fun hcString(@StringRes id: Int): String {
    return LocalLocalizedContext.current.resources.getString(id)
}

@Composable
@ReadOnlyComposable
fun hcString(@StringRes id: Int, vararg formatArgs: Any): String {
    return LocalLocalizedContext.current.resources.getString(id, *formatArgs)
}
