package com.hc05.companion.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hc05.companion.core.designsystem.BadgeTone
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcDetailTopBar
import com.hc05.companion.core.designsystem.HcPanel
import com.hc05.companion.core.designsystem.HcResponsiveContainer
import com.hc05.companion.core.designsystem.HcStatusBadge
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.core.model.AppLanguage

@Composable
fun LanguageSettingsScreen(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onBackClick: () -> Unit
) {
    HcResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(HcColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            HcDetailTopBar(
                title = hcString(LocR.string.language_title),
                backContentDescription = hcString(LocR.string.action_back),
                onBackClick = onBackClick
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "lang_sub") {
                    Text(
                        text = hcString(LocR.string.language_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HcColors.TextSecondary
                    )
                }

                AppLanguage.entries.forEach { language ->
                    item(key = language.code) {
                        val isSelected = language == selectedLanguage
                        HcPanel(
                            modifier = Modifier.heightIn(min = 72.dp),
                            containerColor = if (isSelected) HcColors.PrimaryContainer else HcColors.Surface,
                            borderColor = if (isSelected) HcColors.Primary else HcColors.Border,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            onClick = { onSelectLanguage(language) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = language.nativeName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HcColors.TextPrimary
                                    )
                                    Text(
                                        text = language.englishName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HcColors.TextSecondary
                                    )
                                }
                                if (isSelected) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        HcStatusBadge(
                                            label = hcString(LocR.string.language_active_badge),
                                            tone = BadgeTone.EMERALD,
                                            showDot = false
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = HcColors.Primary
                                        )
                                    }
                                } else {
                                    RadioButton(
                                        selected = false,
                                        onClick = { onSelectLanguage(language) },
                                        colors = RadioButtonDefaults.colors(
                                            unselectedColor = HcColors.BorderStrong
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "lang_note") {
                    Spacer(modifier = Modifier.height(4.dp))
                    HcPanel(
                        containerColor = HcColors.SurfaceSubtle,
                        borderColor = HcColors.Border,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = hcString(LocR.string.language_extensible_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = HcColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}
