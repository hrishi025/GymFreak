package com.gymfreak.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Rowing
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The app's symbol vocabulary. Call sites keep short emoji keys, but they render as one consistent Material icon
 * family (same size, weight and colour) instead of platform emoji, which differ per phone and misalign text.
 */
private val glyphs: Map<String, ImageVector> = mapOf(
    "✅" to Icons.Rounded.CheckCircle, "✔" to Icons.Rounded.CheckCircle,
    "⏱" to Icons.Rounded.Timer, "⏳" to Icons.Rounded.Timer,
    "🔥" to Icons.Rounded.LocalFireDepartment, "💥" to Icons.Rounded.Whatshot,
    "🏋" to Icons.Rounded.FitnessCenter, "💪" to Icons.Rounded.FitnessCenter,
    "🦾" to Icons.Rounded.Rowing, "🛡" to Icons.Rounded.Shield, "🔱" to Icons.Rounded.SportsMma,
    "🦵" to Icons.AutoMirrored.Rounded.DirectionsRun, "🏃" to Icons.AutoMirrored.Rounded.DirectionsRun,
    "👟" to Icons.AutoMirrored.Rounded.DirectionsRun, "🚴" to Icons.AutoMirrored.Rounded.DirectionsBike,
    "🧘" to Icons.Rounded.SelfImprovement, "⭐" to Icons.Rounded.Star,
    "🔁" to Icons.Rounded.Repeat, "🎯" to Icons.Rounded.TrackChanges,
    "❤" to Icons.Rounded.Favorite, "💚" to Icons.Rounded.Favorite, "💙" to Icons.Rounded.Favorite,
    "📈" to Icons.AutoMirrored.Rounded.TrendingUp, "↘" to Icons.AutoMirrored.Rounded.TrendingDown,
    "📉" to Icons.AutoMirrored.Rounded.TrendingDown, "📊" to Icons.Rounded.BarChart,
    "✨" to Icons.Rounded.AutoAwesome, "🗓" to Icons.Rounded.CalendarMonth, "📅" to Icons.Rounded.CalendarMonth,
    "↔" to Icons.Rounded.SwapHoriz, "🏁" to Icons.Rounded.Flag, "📍" to Icons.Rounded.Place,
    "📌" to Icons.Rounded.PushPin, "⚡" to Icons.Rounded.Bolt, "🏆" to Icons.Rounded.EmojiEvents,
    "🥇" to Icons.Rounded.MilitaryTech, "🎖" to Icons.Rounded.MilitaryTech, "🎉" to Icons.Rounded.Celebration,
    "😴" to Icons.Rounded.Bedtime, "💤" to Icons.Rounded.Bedtime, "⌚" to Icons.Rounded.Watch,
    "📶" to Icons.Rounded.SignalCellularAlt, "🎬" to Icons.Rounded.Movie, "🔍" to Icons.Rounded.Search,
    "🏗" to Icons.Rounded.Construction, "🚀" to Icons.Rounded.RocketLaunch, "🗺" to Icons.Rounded.Map,
    "🎨" to Icons.Rounded.Palette, "⚙" to Icons.Rounded.Settings, "🔐" to Icons.Rounded.Lock,
    "🔒" to Icons.Rounded.Lock, "📳" to Icons.Rounded.Vibration, "💡" to Icons.Rounded.Lightbulb,
    "🔔" to Icons.Rounded.Notifications, "📤" to Icons.Rounded.Upload, "📥" to Icons.Rounded.Download,
    "🗑" to Icons.Rounded.DeleteOutline, "ℹ" to Icons.Rounded.Info, "⚠" to Icons.Rounded.Warning,
    "👤" to Icons.Rounded.Person, "🎂" to Icons.Rounded.Cake, "⚖" to Icons.Rounded.MonitorWeight,
    "📏" to Icons.Rounded.Height, "➕" to Icons.Rounded.Add,
    "🌅" to Icons.Rounded.WbSunny, "🏎" to Icons.Rounded.Speed,
    "☀" to Icons.Rounded.WbSunny, "🌙" to Icons.Rounded.Bedtime, "🌆" to Icons.Rounded.Bedtime,
    "🚫" to Icons.Rounded.Warning, "🌬" to Icons.Rounded.AutoAwesome, "📐" to Icons.Rounded.Height,
    "📝" to Icons.Rounded.Info, "🧰" to Icons.Rounded.Construction, "🪑" to Icons.Rounded.Construction,
    "🙂" to Icons.Rounded.Person, "🦴" to Icons.Rounded.AccessibilityNew, "✋" to Icons.Rounded.AccessibilityNew,
    "🍑" to Icons.Rounded.AccessibilityNew, "🦶" to Icons.AutoMirrored.Rounded.DirectionsRun, "⛑" to Icons.Rounded.Warning,
    "✚" to Icons.Rounded.Add, "📱" to Icons.Rounded.Settings, "👑" to Icons.Rounded.EmojiEvents,
    "↗" to Icons.AutoMirrored.Rounded.TrendingUp, "➡" to Icons.Rounded.Add,
    "📸" to Icons.Rounded.Movie, "📦" to Icons.Rounded.BarChart, "🍎" to Icons.Rounded.Favorite,
    "👣" to Icons.AutoMirrored.Rounded.DirectionsRun, "📋" to Icons.Rounded.CalendarMonth,
)

/** Variation selectors and joiners make "⏱️" and "⏱" different strings; normalise before lookup. */
fun glyphIcon(symbol: String): ImageVector? = glyphs[symbol.filterNot { it == '\uFE0F' || it == '\u200D' }.trim()]

/** Fixed-size vector symbol; unknown legacy emoji resolve to the same neutral fitness glyph. */
@Composable
fun Glyph(symbol: String, size: Dp = 18.dp, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Icon(glyphIcon(symbol) ?: Icons.Rounded.AutoAwesome, null, modifier.size(size), tint = tint)
}
