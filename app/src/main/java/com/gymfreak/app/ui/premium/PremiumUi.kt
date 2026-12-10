package com.gymfreak.app.ui.premium

import android.content.Intent
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.gymfreak.app.AppContainer
import fitness.gymfreak.app.BuildConfig
import com.gymfreak.app.ads.Ads
import com.gymfreak.app.data.premium.Premium
import com.gymfreak.app.data.premium.Tier
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.ConfirmDialog
import com.gymfreak.app.ui.components.GlassButton
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.PillCta
import com.gymfreak.app.ui.components.ScallopButton
import com.gymfreak.app.ui.components.StickerPill
import com.gymfreak.app.ui.components.glassFieldColors
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Pop
import kotlinx.coroutines.launch

/** Current tier, provided by AppRoot. Defaults to Basic so previews and early frames never unlock anything. */
val LocalTier = compositionLocalOf { Tier.BASIC }

/** Opens the Premium screen from anywhere (locked features, ad labels). */
val LocalOpenPremium = compositionLocalOf<() -> Unit> { {} }

val Tier.isPremium get() = this == Tier.PREMIUM

/** Runs [action] for Premium users, otherwise opens the Premium screen. */
@Composable
fun rememberPremiumGate(): (action: () -> Unit) -> Unit {
    val tier = LocalTier.current
    val open = LocalOpenPremium.current
    return remember(tier, open) { { action -> if (tier.isPremium) action() else open() } }
}

/** Small "★ PREMIUM" sticker shown on locked items. */
@Composable
fun PremiumBadge(modifier: Modifier = Modifier) {
    StickerPill("★ PREMIUM", Pop.Maroon, modifier, content = Pop.Lime, tilt = -2f, style = MaterialTheme.typography.labelSmall, horizontal = 8.dp, vertical = 2.dp)
}

/** A shareable membership flex badge for the user's profile. Shares only their chosen display name and tier. */
@Composable
fun MembershipBadgeCard(memberName: String, modifier: Modifier = Modifier) {
    val tier = LocalTier.current
    val premium = tier.isPremium
    val context = LocalContext.current
    val accent = if (premium) Pop.Lime else Pop.Pink
    val title = if (premium) "GYMFREAK ELITE" else "GYMFREAK MEMBER"
    val memberType = if (premium) "PREMIUM MEMBER" else "BASIC MEMBER"
    val shareText = buildString {
        if (memberName.isNotBlank()) append(memberName.trim()).append(" · ")
        append("I'm a GymFreak ${tier.label} member 💪🏆")
        append("\n$title · TRAIN HARD, FEEL STRONG")
        append("\n#GymFreak #FeelStrong")
    }

    GlassCard(modifier.fillMaxWidth(), border = androidx.compose.ui.graphics.SolidColor(accent), contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(accent)
                    .border(2.dp, Pop.Maroon, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (premium) "✦" else "★", style = MaterialTheme.typography.displaySmall, color = Pop.Maroon)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                StickerPill(memberType, if (premium) Pop.Maroon else Pop.Teal, content = if (premium) Pop.Lime else Pop.Cream, style = MaterialTheme.typography.labelSmall, horizontal = 9.dp, vertical = 3.dp)
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(
                    if (premium) "All access. No ads. All yours to flex."
                    else "Building strength, one workout at a time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Brand.TextDim,
                )
            }
        }
        GlassButton(
            "Share my badge ↗",
            {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(intent, "Show off your GymFreak badge"))
            },
            Modifier.fillMaxWidth().padding(top = 14.dp),
        )
    }
}

/** Placeholder card for a Premium-only section; tapping it opens the Premium screen. */
@Composable
fun LockedFeatureCard(title: String, body: String, modifier: Modifier = Modifier) {
    val open = LocalOpenPremium.current
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Pop.Lavender.copy(alpha = 0.22f))
            .border(1.5.dp, Pop.Lavender, RoundedCornerShape(22.dp)).clickable(onClick = open).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Pop.Maroon), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Lock, null, tint = Pop.Lime, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
        }
        Text("Unlock ›", style = MaterialTheme.typography.labelMedium, color = Pop.Teal)
    }
}

/**
 * Inline adaptive AdMob banner for Basic users in scrollable content, clearly separated from app UI.
 * Renders nothing for Premium users or until consent + SDK initialization are done.
 */
private enum class BannerLoadState { LOADING, LOADED, FAILED }

@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    if (LocalTier.current.isPremium) return
    val ready by Ads.ready.collectAsStateWithLifecycle()
    if (!ready) return
    val openPremium = LocalOpenPremium.current
    val shape = RoundedCornerShape(12.dp)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val context = LocalContext.current
        val width = (maxWidth - 16.dp).value.toInt().coerceAtLeast(1)
        var loadState by remember(context, width) { mutableStateOf(BannerLoadState.LOADING) }
        var errorCode by remember(context, width) { mutableStateOf<Int?>(null) }
        val retryHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
        val adView = remember(context, width) {
            AdView(context).apply {
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                setAdSize(AdSize.getInlineAdaptiveBannerAdSize(width, 120))
                var attempt = 0
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        attempt = 0
                        loadState = BannerLoadState.LOADED
                        Log.i("GymFreakAds", "Inline banner loaded.")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loadState = BannerLoadState.FAILED
                        errorCode = error.code
                        Log.w("GymFreakAds", "Inline banner failed (${error.domain}/${error.code}): ${error.message}")
                        // No fill is common for new ad units; retry a few times, spaced out to avoid AdMob throttling.
                        if (attempt < BANNER_RETRY_DELAYS_MS.size) {
                            val delayMs = BANNER_RETRY_DELAYS_MS[attempt++]
                            retryHandler.postDelayed({ loadAd(AdRequest.Builder().build()) }, delayMs)
                        }
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }
        DisposableEffect(adView) {
            onDispose {
                retryHandler.removeCallbacksAndMessages(null)
                adView.destroy()
            }
        }
        val loaded = loadState == BannerLoadState.LOADED
        val failed = loadState == BannerLoadState.FAILED
        // Release builds collapse an unfilled slot; the AdView stays alive so a retry can still fill it.
        if (failed && !BuildConfig.DEBUG) {
            AndroidView(factory = { adView }, modifier = Modifier.fillMaxWidth().height(0.dp))
            return@BoxWithConstraints
        }
        Column(
            Modifier.fillMaxWidth().then(
                if (loaded) {
                    Modifier.clip(shape).border(1.dp, Brand.Stroke, shape).padding(horizontal = 8.dp, vertical = 8.dp)
                } else Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().padding(bottom = if (loaded) 6.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when (loadState) {
                        BannerLoadState.LOADING -> "LOADING AD"
                        BannerLoadState.LOADED -> "ADVERTISEMENT"
                        BannerLoadState.FAILED -> "AD UNAVAILABLE · ${adErrorLabel(errorCode)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Brand.TextDim,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "Go ad-free ›",
                    style = MaterialTheme.typography.labelSmall,
                    color = Pop.Teal,
                    modifier = Modifier.clickable(onClick = openPremium),
                )
            }
            AndroidView(factory = { adView }, modifier = Modifier.fillMaxWidth().then(if (failed) Modifier.height(0.dp) else Modifier))
        }
    }
}

private val BANNER_RETRY_DELAYS_MS = longArrayOf(30_000, 60_000, 120_000)

/** Google Mobile Ads load error codes (AdRequest.ERROR_CODE_*). */
private fun adErrorLabel(code: Int?) = when (code) {
    AdRequest.ERROR_CODE_INTERNAL_ERROR -> "0 INTERNAL"
    AdRequest.ERROR_CODE_INVALID_REQUEST -> "1 INVALID REQUEST"
    AdRequest.ERROR_CODE_NETWORK_ERROR -> "2 NETWORK"
    AdRequest.ERROR_CODE_NO_FILL -> "3 NO FILL"
    AdRequest.ERROR_CODE_APP_ID_MISSING -> "8 APP ID MISSING"
    AdRequest.ERROR_CODE_REQUEST_ID_MISMATCH -> "10 REQUEST ID MISMATCH"
    AdRequest.ERROR_CODE_INVALID_AD_STRING -> "11 INVALID AD STRING"
    AdRequest.ERROR_CODE_MEDIATION_NO_FILL -> "9 MEDIATION NO FILL"
    else -> "CODE ${code ?: "?"}"
}

// ---------------------------------------------------------------------------------------------
// Premium screen
// ---------------------------------------------------------------------------------------------

class PremiumViewModel(private val c: AppContainer) : ViewModel() {
    val tier = c.premium.tier.stateIn(this, Tier.BASIC)
    val since = c.premium.since.stateIn(this, null)
    suspend fun redeem(code: String) = c.premium.redeem(code)
    suspend fun revoke() = c.premium.revoke()
}

@Composable
fun PremiumScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, _ -> PremiumViewModel(c) }
    val tier by vm.tier.collectAsStateWithLifecycle()
    val since by vm.since.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var justUnlocked by rememberSaveable { mutableStateOf(false) }
    var confirmRevoke by remember { mutableStateOf(false) }
    val redeem: () -> Unit = {
        scope.launch {
            if (vm.redeem(code)) { justUnlocked = true; error = null; code = "" }
            else error = "That code isn't valid. Check it and try again."
        }
    }

    LazyColumn(Modifier.imePadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                ScallopButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, size = 42.dp)
                Spacer(Modifier.weight(1f))
                Text("MEMBERSHIP", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.size(42.dp))
            }
        }
        item { Hero(tier, since, justUnlocked) }
        if (!tier.isPremium) item {
            GlassCard(Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                Text("Have a Premium code?", style = MaterialTheme.typography.titleLarge)
                Text("Enter it below to unlock Premium on this phone.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.take(32); error = null },
                    label = { Text("Unlock code") },
                    placeholder = { Text("Enter your code") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (code.isNotBlank()) redeem() }),
                    colors = glassFieldColors(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
                PillCta("Unlock Premium", redeem, Modifier.fillMaxWidth().padding(top = 8.dp), enabled = code.isNotBlank())
                Text(
                    "Early-access codes are checked on this phone and can be bypassed by modifying the app. This is a prototype, not a secure purchase system. Store purchases and server-verified licenses are future work.",
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
        item { Text("Basic vs Premium", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 4.dp)) }
        item { ComparisonHeader() }
        items(Premium.features, key = { it.title }) { f ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brand.Glass)
                    .border(1.dp, Brand.Stroke, RoundedCornerShape(18.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1.25f)) {
                    Text("${f.emoji}  ${f.title}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Cell(f.basic, Modifier.weight(1f), highlight = false)
                Cell(f.premium, Modifier.weight(1f), highlight = true)
            }
        }
        if (tier.isPremium) item {
            GlassButton("Remove Premium from this phone", { confirmRevoke = true }, Modifier.fillMaxWidth().padding(top = 6.dp))
        }
        item {
            Text(
                "Basic shows ads from Google AdMob. Before any ad loads you'll be asked for consent where the law requires it, and you can change it in Settings → Ad privacy. Your workouts and profile stay on this phone either way.",
                style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.navigationBarsPadding(),
            )
        }
    }

    if (confirmRevoke) ConfirmDialog(
        "Remove Premium?", "This phone goes back to Basic. You can unlock again with your code.", "Remove",
        onConfirm = { scope.launch { vm.revoke(); justUnlocked = false } }, onDismiss = { confirmRevoke = false },
    )
}

@Composable
private fun Hero(tier: Tier, since: Long?, justUnlocked: Boolean) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Pop.Maroon).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StickerPill(if (tier.isPremium) "★ PREMIUM ACTIVE" else "YOU'RE ON BASIC", if (tier.isPremium) Pop.Lime else Pop.Pink, tilt = -3f, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
            if (justUnlocked) StickerPill("🎉 UNLOCKED", Pop.Tangerine, tilt = 3f, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
        }
        Text("FEEL STRONG\nPREMIUM", style = MaterialTheme.typography.displaySmall, color = Pop.Cream)
        Text(
            if (tier.isPremium) "No ads, every program and every tool are unlocked." else "No ads. Every program. Every plan tool. Full energy plan and watch sync.",
            style = MaterialTheme.typography.bodyMedium, color = Pop.Cream.copy(alpha = 0.85f),
        )
        if (tier.isPremium && since != null) Text(
            "Active since ${ProgramCalendar.format(since / 86_400_000L, "d MMM yyyy")}",
            style = MaterialTheme.typography.labelMedium, color = Pop.Lime,
        )
    }
}

@Composable
private fun ComparisonHeader() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Spacer(Modifier.weight(1.25f))
        Text("BASIC", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        Text("PREMIUM", style = MaterialTheme.typography.labelSmall, color = Pop.Teal, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun Cell(text: String?, modifier: Modifier, highlight: Boolean) {
    Column(modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (text == null) "—" else "✓",
            style = MaterialTheme.typography.titleSmall,
            color = when { text == null -> Brand.TextDim; highlight -> Pop.Teal; else -> Brand.Text },
        )
        if (text != null) Text(text, style = MaterialTheme.typography.labelSmall, color = Brand.TextDim, textAlign = TextAlign.Center)
    }
}
