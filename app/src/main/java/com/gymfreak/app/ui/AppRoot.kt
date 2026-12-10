package com.gymfreak.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Add
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.data.db.SessionKind
import com.gymfreak.app.data.repo.Profile
import com.gymfreak.app.ui.components.success
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.gymfreak.app.ui.components.AuroraBackground
import com.gymfreak.app.ui.components.LocalDockPadding
import com.gymfreak.app.ui.components.tick
import com.gymfreak.app.ui.library.ExerciseDetailScreen
import com.gymfreak.app.ui.library.ExerciseEditScreen
import com.gymfreak.app.ui.library.LibraryScreen
import com.gymfreak.app.ui.plan.PlanBuilderScreen
import com.gymfreak.app.ui.plan.TrainingEditorScreen
import com.gymfreak.app.ui.progress.ExerciseProgressScreen
import com.gymfreak.app.ui.progress.ProgressScreen
import com.gymfreak.app.ui.session.SessionScreen
import com.gymfreak.app.ui.settings.SettingsScreen
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Pop
import com.gymfreak.app.ui.plan.BuilderMode
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import com.gymfreak.app.ui.today.TodayScreen
import com.gymfreak.app.ui.summary.SummaryScreen
import com.gymfreak.app.ui.achievements.AchievementsScreen
import com.gymfreak.app.ui.health.HealthScreen
import com.gymfreak.app.ui.profile.ProfileOverviewScreen
import kotlin.reflect.KClass

private data class Tab(val route: Any, val type: KClass<*>, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(TodayRoute, TodayRoute::class, "Today", Icons.Rounded.Home),
    Tab(TrainingsRoute, TrainingsRoute::class, "Trainings", Icons.Rounded.FitnessCenter),
    Tab(PlanRoute, PlanRoute::class, "Plans", Icons.Rounded.CalendarMonth),
    Tab(ProgressRoute, ProgressRoute::class, "Stats", Icons.Rounded.Insights),
)

private val DockHeight = 56.dp
private val ResumeHeight = 52.dp

private fun isTabSwitch(from: androidx.navigation.NavDestination, to: androidx.navigation.NavDestination) =
    tabs.any { from.hasRoute(it.type) } && tabs.any { to.hasRoute(it.type) }

/** App-wide actions that don't belong to a single screen. */
class ShellViewModel(private val c: com.gymfreak.app.AppContainer) : androidx.lifecycle.ViewModel() {
    val active = c.sessions.observeActive().stateIn(this, null)
    val tier = c.premium.tier.stateIn(this, null)
    val profile = c.profile.profile.map<Profile, Profile?> { it }.stateIn(this, null)
}

@Composable
fun AppRoot() {
    val nav = rememberNavController()
    val shell = appViewModel { c, _ -> ShellViewModel(c) }
    val entry by nav.currentBackStackEntryAsState()
    val destination = entry?.destination
    val isPicker = destination?.hasRoute(LibraryRoute::class) == true &&
        entry?.toRoute<LibraryRoute>()?.let { it.pickForTraining > 0 || it.pickForSession > 0 } == true
    val showDock = !isPicker && tabs.any { tab -> destination?.hasRoute(tab.type) == true }
    val active by shell.active.collectAsStateWithLifecycle()
    val loadedTier by shell.tier.collectAsStateWithLifecycle()
    val profile by shell.profile.collectAsStateWithLifecycle()
    val tier = loadedTier ?: com.gymfreak.app.data.premium.Tier.BASIC
    val activity = androidx.activity.compose.LocalActivity.current
    // Unknown age receives child ad treatment; wait for the local profile before the first request.
    LaunchedEffect(loadedTier, profile) {
        val userProfile = profile
        if (loadedTier == com.gymfreak.app.data.premium.Tier.BASIC && activity != null && userProfile != null) {
            com.gymfreak.app.ads.Ads.start(activity, userProfile)
        }
    }
    val openPremium = remember(nav) { { nav.navigate(PremiumRoute) { launchSingleTop = true } } }
    // Health & watch sync is a Premium feature; Basic users land on the Premium screen instead.
    val openHealth: () -> Unit = { if (tier == com.gymfreak.app.data.premium.Tier.PREMIUM) nav.navigate(HealthRoute) else openPremium() }
    val showResume = showDock && active != null
    val dockPadding = when {
        !showDock -> 0.dp
        showResume -> DockHeight + ResumeHeight + 48.dp
        else -> DockHeight + 36.dp
    }

    AuroraBackground {
        CompositionLocalProvider(
            LocalDockPadding provides dockPadding,
            com.gymfreak.app.ui.premium.LocalTier provides tier,
            com.gymfreak.app.ui.premium.LocalOpenPremium provides openPremium,
        ) {
            NavHost(
                navController = nav,
                startDestination = TodayRoute,
                modifier = Modifier.fillMaxSize(),
                // Keep screen changes quick: a brief tab crossfade, tiny push slide, and instant back.
                enterTransition = {
                    if (isTabSwitch(initialState.destination, targetState.destination)) fadeIn(tween(90))
                    else fadeIn(tween(110)) + slideInHorizontally(tween(120, easing = FastOutSlowInEasing)) { it / 18 }
                },
                exitTransition = {
                    if (isTabSwitch(initialState.destination, targetState.destination)) fadeOut(tween(90))
                    else ExitTransition.None
                },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                composable<TodayRoute> {
                    TodayScreen(
                        openSession = { nav.navigate(SessionRoute(it)) },
                        openHealth = openHealth,
                        openStats = { nav.navigate(ProgressRoute) { launchSingleTop = true } },
                        openSettings = { nav.navigate(SettingsRoute) },
                        openProfile = { nav.navigate(ProfileRoute) },
                        openExercise = { nav.navigate(ExerciseDetailRoute(it)) },
                        openPlan = { nav.navigate(PlanRoute) { launchSingleTop = true } },
                        openLibrary = { nav.navigate(LibraryRoute()) { launchSingleTop = true } },
                    )
                }
                composable<PlanRoute> {
                    PlanBuilderScreen(
                        mode = BuilderMode.Plans,
                        openTraining = { nav.navigate(TrainingEditorRoute(it)) },
                        openLibrary = { nav.navigate(LibraryRoute()) },
                        openProgram = { nav.navigate(ProgramDetailRoute(it)) },
                        openPlanEditor = { nav.navigate(PlanEditorRoute(it)) },
                    )
                }
                composable<PlanEditorRoute> {
                    com.gymfreak.app.ui.plan.PlanEditorScreen(
                        onBack = nav::popBackStack,
                        openTraining = { nav.navigate(TrainingEditorRoute(it)) },
                        openPlan = { id -> nav.navigate(PlanEditorRoute(id)) { popUpTo<PlanEditorRoute> { inclusive = true } } },
                    )
                }
                composable<ProgramDetailRoute> {
                    com.gymfreak.app.ui.plan.ProgramDetailScreen(
                        onBack = nav::popBackStack,
                        onUsed = nav::popBackStack,
                        openExercise = { nav.navigate(ExerciseDetailRoute(it)) },
                    )
                }
                composable<TrainingsRoute> {
                    PlanBuilderScreen(
                        mode = BuilderMode.Trainings,
                        openTraining = { nav.navigate(TrainingEditorRoute(it)) },
                        openLibrary = { nav.navigate(LibraryRoute()) },
                        openProgram = { nav.navigate(ProgramDetailRoute(it)) },
                    )
                }
                composable<TrainingEditorRoute> {
                    TrainingEditorScreen(
                        onBack = nav::popBackStack,
                        addExercises = { trainingId -> nav.navigate(LibraryRoute(pickForTraining = trainingId)) },
                        openExercise = { nav.navigate(ExerciseDetailRoute(it)) },
                    )
                }
                composable<LibraryRoute> {
                    LibraryScreen(
                        onBack = nav::popBackStack,
                        openExercise = { nav.navigate(ExerciseDetailRoute(it)) },
                        onCreate = { nav.navigate(ExerciseEditRoute()) },
                    )
                }
                composable<ExerciseDetailRoute> {
                    ExerciseDetailScreen(
                        onBack = nav::popBackStack,
                        edit = { nav.navigate(ExerciseEditRoute(it)) },
                        openProgress = { id, name -> nav.navigate(ExerciseProgressRoute(id, name)) },
                        openExercise = { nav.navigate(ExerciseDetailRoute(it)) },
                        onQuickLog = { sessionId ->
                            val previousSessionId = nav.previousBackStackEntry
                                ?.takeIf { it.destination.hasRoute(SessionRoute::class) }
                                ?.let { runCatching { it.toRoute<SessionRoute>().sessionId }.getOrNull() }
                            if (previousSessionId == sessionId) nav.popBackStack()
                            else nav.navigate(SessionRoute(sessionId))
                        },
                    )
                }
                composable<ExerciseEditRoute> { ExerciseEditScreen(onDone = nav::popBackStack) }
                composable<SessionRoute> {
                    SessionScreen(
                        onBack = nav::popBackStack,
                        onFinished = { id -> nav.navigate(SummaryRoute(id)) { popUpTo<SessionRoute> { inclusive = true } } },
                        openExercise = { nav.navigate(ExerciseDetailRoute(it)) },
                    )
                }
                composable<ProgressRoute> {
                    ProgressScreen(
                        openTrophies = { nav.navigate(AchievementsRoute) },
                        openHealth = openHealth,
                        openSession = { nav.navigate(SessionRoute(it)) },
                        openExercise = { id, name -> nav.navigate(ExerciseProgressRoute(id, name)) },
                    )
                }
                composable<ExerciseProgressRoute> {
                    ExerciseProgressScreen(onBack = nav::popBackStack, openSession = { nav.navigate(SessionRoute(it)) })
                }
                composable<SettingsRoute> {
                    SettingsScreen(
                        onBack = nav::popBackStack,
                        openHealth = openHealth,
                        openProfile = { nav.navigate(ProfileRoute) },
                    )
                }
                composable<ProfileRoute> { ProfileOverviewScreen(onBack = nav::popBackStack) }
                composable<SummaryRoute> { SummaryScreen(onDone = nav::popBackStack) }
                composable<AchievementsRoute> { AchievementsScreen(onBack = nav::popBackStack) }
                composable<HealthRoute> {
                    if (tier == com.gymfreak.app.data.premium.Tier.PREMIUM) {
                        HealthScreen(onBack = nav::popBackStack)
                    } else {
                        LaunchedEffect(Unit) {
                            nav.popBackStack()
                            openPremium()
                        }
                    }
                }
                composable<PremiumRoute> { com.gymfreak.app.ui.premium.PremiumScreen(onBack = nav::popBackStack) }
            }
        }

        androidx.compose.foundation.layout.Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                visible = showResume,
                enter = slideInVertically(tween(160)) { it / 2 } + fadeIn(tween(140)),
                exit = fadeOut(tween(100)),
            ) {
                active?.let { session -> ResumePill(session.startedAt) { nav.navigate(SessionRoute(session.id)) } }
            }
            AnimatedVisibility(
                visible = showDock,
                enter = slideInVertically(tween(140)) { it } + fadeIn(tween(120)),
                exit = slideOutVertically(tween(120)) { it } + fadeOut(tween(90)),
            ) {
                NavDock(
                    selected = tabs.indexOfFirst { destination?.hasRoute(it.type) == true },
                    onSelect = { tab ->
                        nav.navigate(tab.route) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        }
    }
}

/** Feel Strong bottom bar: a deep maroon pill; the active tab becomes a lime pill with its label. */
@Composable
private fun NavDock(selected: Int, onSelect: (Tab) -> Unit) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    Box(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Brand.Night.copy(alpha = 0.92f), Brand.Night)))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().height(DockHeight).clip(CircleShape).background(Pop.Maroon).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, tab ->
                val active = i == selected
                val bg by animateColorAsState(if (active) Pop.Lime else Color.Transparent, tween(160), label = "tabBg")
                val tint by animateColorAsState(if (active) Pop.Maroon else Pop.Cream.copy(alpha = 0.72f), tween(160), label = "tab")
                Row(
                    Modifier.weight(if (active) 1.6f else 1f).fillMaxHeight().clip(CircleShape).background(bg)
                        .clickable(remember { MutableInteractionSource() }, indication = null) { if (!active) haptics.tick(); onSelect(tab) }
                        .animateContentSize(spring(stiffness = 700f)),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(tab.icon, tab.label, tint = tint, modifier = Modifier.size(19.dp))
                    if (active) {
                        Spacer(Modifier.width(6.dp))
                        Text(tab.label, style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Floating "Workout In Progress" pill shown above the dock while a session is running. */
@Composable
private fun ResumePill(startedAt: Long, onClick: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "live").animateFloat(0.35f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "dot")
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val secs = ((now - startedAt) / 1000).coerceAtLeast(0)
    val elapsed = if (secs >= 3600) "%d:%02d:%02d".format(secs / 3600, secs % 3600 / 60, secs % 60) else "%02d:%02d".format(secs / 60, secs % 60)
    Row(
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(ResumeHeight).clip(CircleShape).background(Pop.Maroon)
            .border(2.dp, Pop.Lime, CircleShape).clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).alpha(pulse).clip(CircleShape).background(Pop.Lime))
        Spacer(Modifier.width(10.dp))
        Text("WORKOUT IN PROGRESS", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), color = Pop.Cream, modifier = Modifier.weight(1f), maxLines = 1)
        Text(elapsed, style = MaterialTheme.typography.labelMedium, color = Pop.Maroon, modifier = Modifier.clip(CircleShape).background(Pop.Lime).padding(horizontal = 10.dp, vertical = 4.dp))
        Spacer(Modifier.width(8.dp))
        Text("RESUME ›", style = MaterialTheme.typography.labelMedium, color = Pop.Cream)
    }
}
