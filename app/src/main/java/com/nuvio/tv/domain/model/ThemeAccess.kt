package com.nuvio.tv.domain.model

// Every colour theme is drawn on the device, so this build offers all of them.
private val featuredThemes = listOf(
    AppTheme.NUVIO,
    AppTheme.GOLD,
    AppTheme.JADE,
    AppTheme.ROSE_GOLD,
    AppTheme.ARCTIC_BLUE,
    AppTheme.GRAPHITE,
    AppTheme.AMETHYST,
    AppTheme.BLOSSOM,
    AppTheme.LAGOON,
    AppTheme.SUNSET,
    AppTheme.SKY
)

fun availableAppThemes(): List<AppTheme> =
    featuredThemes + AppTheme.entries.filterNot { it in featuredThemes || it == AppTheme.CUSTOM } + AppTheme.CUSTOM

fun resolveAppTheme(selectedTheme: AppTheme?): AppTheme = selectedTheme ?: AppTheme.NUVIO
