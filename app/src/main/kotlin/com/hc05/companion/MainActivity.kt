package com.hc05.companion

import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hc05.companion.core.designsystem.HcTheme
import com.hc05.companion.core.localization.ProvideHcLocalization
import com.hc05.companion.core.model.ThemePreference
import com.hc05.companion.ui.launch.HcStartupLaunchOverlay
import com.hc05.companion.ui.navigation.Hc05Root
import com.hc05.companion.ui.onboarding.HcOnboardingFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        val hcApp = application as Hc05Application
        val container = hcApp.container
        val animatorScale = Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        val reduceMotion = animatorScale <= 0f
        val shouldPlayColdIntro =
            savedInstanceState == null && !hcApp.hasPlayedColdLaunchIntro && !reduceMotion
        if (!hcApp.hasPlayedColdLaunchIntro) {
            hcApp.hasPlayedColdLaunchIntro = true
        }

        var isFirstFramePrepared = false
        splashScreen.setKeepOnScreenCondition { !isFirstFramePrepared }

        // Instant handoff: OS splash shares identical #F7F8F4 canvas and 48dp cross with Compose frame 0.
        splashScreen.setOnExitAnimationListener { splashViewProvider ->
            splashViewProvider.remove()
        }

        setContent {
            val scope = rememberCoroutineScope()
            val currentLanguage by container.languageManager.currentLanguage.collectAsStateWithLifecycle()
            val themePreference by container.themePreferences.themePreference.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (themePreference) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            // Loaded cleanly from Jetpack DataStore before releasing the OS splash.
            var initialStateLoaded by remember { mutableStateOf(false) }
            var onboardingCompleted by remember { mutableStateOf(false) }
            var isDemoOnboardingActive by remember { mutableStateOf(false) }
            var homeResetSignal by remember { mutableIntStateOf(0) }

            var showLaunchOverlay by remember { mutableStateOf(shouldPlayColdIntro) }
            var startIntroTimeline by remember { mutableStateOf(!shouldPlayColdIntro) }

            LaunchedEffect(Unit) {
                // Hydrate persisted language and onboarding status from Jetpack DataStore offline.
                container.languageManager.awaitInitialized()
                val completed = container.onboardingPreferences.isOnboardingCompleted()
                onboardingCompleted = completed
                initialStateLoaded = true

                if (completed) {
                    withTimeoutOrNull(450L) {
                        container.repository.observeWorkerProfile().filterNotNull().first()
                    }
                }
                withFrameNanos { }
                withFrameNanos { }
                isFirstFramePrepared = true
                if (shouldPlayColdIntro) {
                    startIntroTimeline = true
                }
            }

            val darkSystemBars = useDarkTheme && !showLaunchOverlay
            LaunchedEffect(darkSystemBars) {
                val style = if (darkSystemBars) {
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
                HcTheme(
                    darkTheme = useDarkTheme,
                    reduceMotion = reduceMotion
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (initialStateLoaded) {
                            val showOnboarding = !onboardingCompleted || isDemoOnboardingActive

                            if (isDemoOnboardingActive) {
                                BackHandler {
                                    container.languageManager.restorePersistedLanguage()
                                    isDemoOnboardingActive = false
                                    homeResetSignal++
                                }
                            }

                            AnimatedContent(
                                targetState = showOnboarding,
                                transitionSpec = {
                                    val duration = if (reduceMotion) 0 else 240
                                    fadeIn(tween(duration)) togetherWith fadeOut(tween(duration))
                                },
                                label = "root_onboarding_gate"
                            ) { displayingOnboarding ->
                                if (displayingOnboarding) {
                                    val finishOnboarding: () -> Unit = {
                                        if (isDemoOnboardingActive) {
                                            container.languageManager.restorePersistedLanguage()
                                            isDemoOnboardingActive = false
                                            homeResetSignal++
                                        } else {
                                            onboardingCompleted = true
                                            scope.launch {
                                                container.onboardingPreferences.setOnboardingCompleted(true)
                                            }
                                        }
                                    }
                                    HcOnboardingFlow(
                                        selectedLanguage = currentLanguage,
                                        reduceMotion = reduceMotion,
                                        onSelectLanguage = { lang ->
                                            if (isDemoOnboardingActive) {
                                                container.languageManager.setTemporaryPreviewLanguage(lang)
                                            } else {
                                                container.languageManager.setLanguage(lang)
                                            }
                                        },
                                        onSkip = finishOnboarding,
                                        onComplete = finishOnboarding
                                    )
                                } else {
                                    Hc05Root(
                                        container = container,
                                        homeResetSignal = homeResetSignal,
                                        onReplayDemoOnboarding = {
                                            isDemoOnboardingActive = true
                                        }
                                    )
                                }
                            }
                        }

                        if (showLaunchOverlay) {
                            HcStartupLaunchOverlay(
                                startAnimation = startIntroTimeline,
                                onCompleted = { showLaunchOverlay = false }
                            )
                        }
                    }
                }
            }
        }
    }
}
