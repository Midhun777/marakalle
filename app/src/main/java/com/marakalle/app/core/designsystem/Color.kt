package com.marakalle.app.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class MarakalleColors(
    val canvas: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val surfaceButter: Color,
    val surfaceMint: Color,
    val surfacePeach: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val border: Color,
    val borderStrong: Color,
    val shadow: Color,
    val divider: Color,
    val vermilion: Color,
    val vermilionDeep: Color,
    val onVermilion: Color,
    val marigold: Color,
    val onMarigold: Color,
    val teal: Color,
    val onTeal: Color,
    val cobalt: Color,
    val onCobalt: Color,
    val berry: Color,
    val onBerry: Color,
    val ctaDark: Color,
    val onCtaDark: Color,
    val isDark: Boolean,
)

val MarakalleLightColors = MarakalleColors(
    canvas = Color(0xFFFBF5F1),         // Warm retro paper cream
    surface = Color(0xFFFFFFFF),        // Crisp white card
    surfaceMuted = Color(0xFFF3E8E2),   // Soft blush cream (inactive cards)
    surfaceButter = Color(0xFFFEF3C7),  // Warm butter highlight card
    surfaceMint = Color(0xFFD9F7F0),    // Soft mint wash
    surfacePeach = Color(0xFFFDE4DB),   // Soft vermilion wash
    ink = Color(0xFF18171B),            // Charcoal black ink
    inkMuted = Color(0xFF5A5662),       // Accessible secondary ink (6.7:1 on cream)
    inkSubtle = Color(0xFF837E8B),      // Subtle helper text
    border = Color(0xFF18171B),         // Defined Neo-Brutalist ink stroke
    borderStrong = Color(0xFF18171B),
    shadow = Color(0xFF18171B),         // Restrained hard offset ink shadow
    divider = Color(0xFFE7DCD6),
    vermilion = Color(0xFFEE5626),      // Sunset Vermilion brand accent
    vermilionDeep = Color(0xFFD14317),  // AA-contrast fill for small white text
    onVermilion = Color(0xFFFFFFFF),
    marigold = Color(0xFFF6C324),       // Friendly retro marigold yellow
    onMarigold = Color(0xFF18171B),
    teal = Color(0xFF07B596),           // Lagoon teal (success / active)
    onTeal = Color(0xFF18171B),
    cobalt = Color(0xFF2854D8),         // Sparing cobalt accent (Study/Work)
    onCobalt = Color(0xFFFFFFFF),
    berry = Color(0xFFD93F5E),          // High priority / destructive
    onBerry = Color(0xFFFFFFFF),
    ctaDark = Color(0xFF18171B),        // Bold dark pill CTA (reference-inspired)
    onCtaDark = Color(0xFFFFFFFF),
    isDark = false,
)

val MarakalleDarkColors = MarakalleColors(
    canvas = Color(0xFF141317),         // Warm obsidian ink
    surface = Color(0xFF1F1D24),        // Elevated card surface
    surfaceMuted = Color(0xFF292630),   // Inactive / grouped surface
    surfaceButter = Color(0xFF2E2818),  // Warm dark amber wash
    surfaceMint = Color(0xFF162C28),    // Warm dark mint wash
    surfacePeach = Color(0xFF33201B),   // Warm dark vermilion wash
    ink = Color(0xFFF6F1EB),            // Soft warm ivory ink
    inkMuted = Color(0xFFB8B2BF),       // High-legibility secondary text
    inkSubtle = Color(0xFF8A8493),
    border = Color(0xFF423D4B),         // Calm crisp border for daily night comfort
    borderStrong = Color(0xFFEAE2DA),   // Bright ink highlight for active/hero cards
    shadow = Color(0xFF0A090C),
    divider = Color(0xFF302C38),
    vermilion = Color(0xFFF46A3E),
    vermilionDeep = Color(0xFFD94B1F),
    onVermilion = Color(0xFF18171B),
    marigold = Color(0xFFF8CE46),
    onMarigold = Color(0xFF18171B),
    teal = Color(0xFF1DD1B0),
    onTeal = Color(0xFF141317),
    cobalt = Color(0xFF668AF5),
    onCobalt = Color(0xFF141317),
    berry = Color(0xFFF26D86),
    onBerry = Color(0xFF141317),
    ctaDark = Color(0xFFF6F1EB),
    onCtaDark = Color(0xFF18171B),
    isDark = true,
)

fun categoryColor(colorHex: Long): Color = Color(colorHex)

/** Picks accessible dark or white foreground ink over any flat retro fill color. */
fun readableInkOn(background: Color): Color {
    val luminance = 0.299f * background.red + 0.587f * background.green + 0.114f * background.blue
    return if (luminance > 0.52f) Color(0xFF18171B) else Color(0xFFFFFFFF)
}
