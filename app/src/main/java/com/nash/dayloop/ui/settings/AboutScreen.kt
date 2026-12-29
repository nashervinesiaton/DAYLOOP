package com.nash.dayloop.ui.settings

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nash.dayloop.R
import com.nash.dayloop.ui.components.DayloopIcons
import com.nash.dayloop.ui.theme.DAYLOOPTheme
import com.nash.dayloop.ui.theme.DayloopMotion
import com.nash.dayloop.ui.theme.DayloopTheme
import com.nash.dayloop.ui.theme.rememberReducedMotion

@Immutable
data class DayloopAppInfo(
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val packageName: String,
    val platform: String = "Android"
) {
    fun formattedVersion(unavailableLabel: String): String = when {
        versionName.isBlank() -> unavailableLabel
        versionCode > 0L -> "$versionName ($versionCode)"
        else -> versionName
    }
}

fun readDayloopAppInfo(context: Context): DayloopAppInfo {
    val packageManager = context.packageManager
    val packageName = context.packageName
    val packageInfo = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
    }.getOrNull()

    val appName = runCatching {
        context.applicationInfo.loadLabel(packageManager)?.toString()
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: context.getString(R.string.app_name)

    val versionName = packageInfo?.versionName?.takeIf { it.isNotBlank() }.orEmpty()
    val versionCode = packageInfo?.let { info ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    } ?: 0L

    return DayloopAppInfo(
        appName = appName,
        versionName = versionName,
        versionCode = versionCode,
        packageName = packageName,
        platform = context.getString(R.string.about_platform_android)
    )
}

private data class AboutFeature(
    val icon: ImageVector,
    val titleRes: Int,
    val descriptionRes: Int
)

private val DayloopFeatures = listOf(
    AboutFeature(
        icon = DayloopIcons.Tasks,
        titleRes = R.string.about_feature_tasks_title,
        descriptionRes = R.string.about_feature_tasks_desc
    ),
    AboutFeature(
        icon = DayloopIcons.Planner,
        titleRes = R.string.about_feature_planning_title,
        descriptionRes = R.string.about_feature_planning_desc
    ),
    AboutFeature(
        icon = DayloopIcons.Bolt,
        titleRes = R.string.about_feature_flow_title,
        descriptionRes = R.string.about_feature_flow_desc
    ),
    AboutFeature(
        icon = DayloopIcons.Insights,
        titleRes = R.string.about_feature_reflection_title,
        descriptionRes = R.string.about_feature_reflection_desc
    ),
    AboutFeature(
        icon = DayloopIcons.Clock,
        titleRes = R.string.about_feature_focus_title,
        descriptionRes = R.string.about_feature_focus_desc
    ),
    AboutFeature(
        icon = DayloopIcons.Bell,
        titleRes = R.string.about_feature_reminders_title,
        descriptionRes = R.string.about_feature_reminders_desc
    )
)

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    topPadding: Dp,
    bottomClearance: Dp,
    modifier: Modifier = Modifier,
    appInfoOverride: DayloopAppInfo? = null
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val colors = DayloopTheme.colors
    val reducedMotion = rememberReducedMotion()

    val appInfo = appInfoOverride ?: remember(context) {
        readDayloopAppInfo(context)
    }

    var entered by remember { mutableStateOf(isPreview || reducedMotion) }
    LaunchedEffect(Unit) {
        entered = true
    }

    val identityAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = DayloopMotion.entranceSpec(durationMillis = 360, reducedMotion = reducedMotion),
        label = "about_identity_alpha"
    )
    val identityScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.94f,
        animationSpec = DayloopMotion.entranceSpec(durationMillis = 400, reducedMotion = reducedMotion),
        label = "about_identity_scale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = DayloopMotion.entranceSpec(
            durationMillis = 360,
            delayMillis = 70,
            reducedMotion = reducedMotion
        ),
        label = "about_content_alpha"
    )
    val contentOffset by animateDpAsState(
        targetValue = if (entered) 0.dp else 8.dp,
        animationSpec = DayloopMotion.entranceSpec(
            durationMillis = 380,
            delayMillis = 70,
            reducedMotion = reducedMotion
        ),
        label = "about_content_offset"
    )

    BackHandler(enabled = true) {
        onBack()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = topPadding + 6.dp)
            .padding(bottom = bottomClearance.coerceAtLeast(24.dp))
            .padding(horizontal = 20.dp)
    ) {
        AboutBackHeader(onBack = onBack)

        Spacer(modifier = Modifier.height(18.dp))

        // 1. App Identity
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = identityAlpha
                    scaleX = identityScale
                    scaleY = identityScale
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(80.dp),
                shape = RoundedCornerShape(22.dp),
                color = colors.surfacePrimary,
                shadowElevation = if (colors.isDark) 6.dp else 3.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = colors.borderSubtle.copy(alpha = if (colors.isDark) 0.45f else 0.85f)
                )
            ) {
                Image(
                    painter = painterResource(R.drawable.dayloop_icon_art),
                    contentDescription = stringResource(R.string.about_icon_description),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = appInfo.appName,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.opening_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )

            if (appInfo.versionName.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.surfaceTinted.copy(alpha = if (colors.isDark) 0.85f else 0.9f))
                        .padding(horizontal = 11.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.about_version_badge, appInfo.versionName),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.brandPrimaryText
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = contentOffset)
                .graphicsLayer { alpha = contentAlpha }
        ) {
            Spacer(modifier = Modifier.height(28.dp))
            HorizontalDivider(thickness = 1.dp, color = colors.divider)
            Spacer(modifier = Modifier.height(22.dp))

            // 2. About DAYLOOP
            AboutSectionLabel(text = stringResource(R.string.about_section_about))
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = 22.sp
                ),
                color = colors.textSecondary
            )

            Spacer(modifier = Modifier.height(22.dp))
            HorizontalDivider(thickness = 1.dp, color = colors.divider)
            Spacer(modifier = Modifier.height(22.dp))

            // 3. Features Overview (non-clickable)
            AboutSectionLabel(text = stringResource(R.string.about_section_features))
            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                DayloopFeatures.forEach { feature ->
                    AboutFeatureRow(feature = feature)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            HorizontalDivider(thickness = 1.dp, color = colors.divider)
            Spacer(modifier = Modifier.height(22.dp))

            // 4. App Information
            AboutSectionLabel(text = stringResource(R.string.about_section_info))
            Spacer(modifier = Modifier.height(12.dp))
            val unavailable = stringResource(R.string.about_version_unavailable)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AboutInfoRow(
                    label = stringResource(R.string.about_info_app_name),
                    value = appInfo.appName
                )
                AboutInfoRow(
                    label = stringResource(R.string.about_info_version),
                    value = appInfo.formattedVersion(unavailable),
                    useTabularNumbers = true
                )
                AboutInfoRow(
                    label = stringResource(R.string.about_info_package),
                    value = appInfo.packageName
                )
                AboutInfoRow(
                    label = stringResource(R.string.about_info_platform),
                    value = appInfo.platform
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            HorizontalDivider(thickness = 1.dp, color = colors.divider)
            Spacer(modifier = Modifier.height(22.dp))

            // 5. Credits & Technology (only factual, project-established details)
            AboutSectionLabel(text = stringResource(R.string.about_section_credits))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.about_built_with_note),
                style = MaterialTheme.typography.bodySmall.copy(
                    lineHeight = 19.sp
                ),
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun AboutBackHeader(onBack: () -> Unit) {
    val colors = DayloopTheme.colors
    val backDescription = stringResource(R.string.about_back_accessibility)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val backAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.6f else 1f,
        animationSpec = DayloopMotion.fastSpec(rememberReducedMotion()),
        label = "about_back_alpha"
    )

    Row(
        modifier = Modifier
            .offset(x = (-8).dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = colors.brandPrimary),
                role = Role.Button,
                onClick = onBack
            )
            .semantics { contentDescription = backDescription }
            .heightIn(min = 48.dp)
            .padding(start = 4.dp, end = 12.dp)
            .graphicsLayer { alpha = backAlpha },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = DayloopIcons.ChevronLeft,
            contentDescription = null,
            tint = colors.brandPrimaryText,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Medium
            ),
            color = colors.brandPrimaryText
        )
    }
}

@Composable
private fun AboutSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.15.sp
        ),
        color = DayloopTheme.colors.textSecondary,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun AboutFeatureRow(feature: AboutFeature) {
    val colors = DayloopTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(colors.surfaceTinted.copy(alpha = if (colors.isDark) 0.72f else 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = feature.icon,
                contentDescription = null,
                tint = colors.brandPrimaryText,
                modifier = Modifier.size(16.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(feature.titleRes),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textPrimary
            )
            Text(
                text = stringResource(feature.descriptionRes),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun AboutInfoRow(
    label: String,
    value: String,
    useTabularNumbers: Boolean = false
) {
    val colors = DayloopTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(end = 16.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = if (useTabularNumbers) "tnum" else null
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Preview(name = "About DAYLOOP (Light)", widthDp = 390, heightDp = 960, showBackground = true)
@Composable
private fun AboutScreenLightPreview() {
    DAYLOOPTheme(darkTheme = false) {
        Surface(color = DayloopTheme.colors.background) {
            AboutScreen(
                onBack = {},
                topPadding = 24.dp,
                bottomClearance = 108.dp,
                appInfoOverride = DayloopAppInfo(
                    appName = "DAYLOOP",
                    versionName = "1.0",
                    versionCode = 1L,
                    packageName = "com.nash.dayloop"
                )
            )
        }
    }
}

@Preview(name = "About DAYLOOP (Dark)", widthDp = 390, heightDp = 960, showBackground = true)
@Composable
private fun AboutScreenDarkPreview() {
    DAYLOOPTheme(darkTheme = true) {
        Surface(color = DayloopTheme.colors.background) {
            AboutScreen(
                onBack = {},
                topPadding = 24.dp,
                bottomClearance = 108.dp,
                appInfoOverride = DayloopAppInfo(
                    appName = "DAYLOOP",
                    versionName = "1.0",
                    versionCode = 1L,
                    packageName = "com.nash.dayloop"
                )
            )
        }
    }
}
