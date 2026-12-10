package com.gymfreak.app.ui.session

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.SetLogEntity
import com.gymfreak.app.data.db.SetOrigin
import com.gymfreak.app.data.repo.AppSettings
import com.gymfreak.app.domain.Replacement
import com.gymfreak.app.domain.Replacements
import com.gymfreak.app.ui.SessionRoute
import com.gymfreak.app.ui.stateIn
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** A running countdown: rest between sets (persisted on the session) or the work time of a timed set (in memory). */
data class ActiveTimer(
    val label: String,
    val endsAt: Long,
    val totalSeconds: Int,
    val isRest: Boolean,
    val setId: Long? = null,
    /** Remaining time when paused (rest only); [endsAt] is then meaningless. */
    val pausedRemainingMs: Long? = null,
) {
    val paused get() = pausedRemainingMs != null
}

class SessionViewModel(private val c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    val sessionId = handle.toRoute<SessionRoute>().sessionId
    val session = c.sessions.observeSession(sessionId).stateIn(this, null)
    private val allExercises = c.exercises.observeAll().stateIn(this, emptyList())
    val exercises = allExercises.map { list -> list.associateBy { it.id } }.stateIn(this, emptyMap())
    val settings = c.settings.settings.stateIn(this, AppSettings())
    val recentIds = c.sessions.observeRecentExerciseIds().stateIn(this, emptyList())

    private val work = MutableStateFlow<ActiveTimer?>(null)
    private var workJob: Job? = null
    private var restLabel = "Rest"

    /** Rest comes from the session row so it survives process death; a timed set's countdown wins while it runs. */
    val timer = combine(session, work) { s, w ->
        w ?: s?.session?.let { row ->
            when {
                row.finishedAt != null -> null
                row.restPausedRemainingMs != null -> ActiveTimer(restLabel, 0, row.restTotalSeconds ?: 0, isRest = true, pausedRemainingMs = row.restPausedRemainingMs)
                row.restEndsAt != null && row.restEndsAt > System.currentTimeMillis() -> ActiveTimer(restLabel, row.restEndsAt, row.restTotalSeconds ?: 0, isRest = true)
                else -> null
            }
        }
    }.stateIn(this, null)

    init {
        // In the foreground the app ends rest itself (haptics) and cancels the background alarm, so it never alerts twice.
        viewModelScope.launch {
            var restJob: Job? = null
            session.filterNotNull().map { it.session.restEndsAt }.distinctUntilChanged().collect { endsAt ->
                restJob?.cancel()
                if (endsAt == null) return@collect
                restJob = launch {
                    delay((endsAt - System.currentTimeMillis() - 300).coerceAtLeast(0))
                    c.restTimer.stop(sessionId)
                    if (settings.value.vibrateOnRestEnd) c.haptics.restFinished()
                }
            }
        }
    }

    private fun launch(block: suspend () -> Unit) { viewModelScope.launch { block() } }

    fun update(set: SetLogEntity) = launch { c.sessions.updateSet(set) }

    fun toggle(set: SetLogEntity) = launch {
        val updated = c.sessions.toggleSet(set)
        val running = session.value?.session?.finishedAt == null
        if (!updated.completed && running) {
            if (work.value?.setId == set.id) {
                workJob?.cancel()
                work.value = null
            }
            c.restTimer.stop(sessionId)
            return@launch
        }
        if (updated.completed && running && work.value?.setId == set.id) {
            workJob?.cancel()
            work.value = null
        }
        if (updated.completed && running && set.restSeconds > 0) {
            restLabel = set.exerciseName
            c.restTimer.start(sessionId, set.restSeconds, set.exerciseName)
        }
    }

    /** Starts a work countdown for a timed set; the set is ticked automatically when it ends. */
    fun startWork(set: SetLogEntity) {
        val seconds = set.durationSeconds ?: set.target ?: return
        workJob?.cancel()
        val t = ActiveTimer(set.exerciseName, System.currentTimeMillis() + seconds * 1000L, seconds, isRest = false, setId = set.id)
        work.value = t
        scheduleWorkCompletion(t, stopRest = true)
    }

    private fun scheduleWorkCompletion(timer: ActiveTimer, stopRest: Boolean = false) {
        workJob?.cancel()
        workJob = viewModelScope.launch {
            if (stopRest) c.restTimer.stop(sessionId)
            delay((timer.endsAt - System.currentTimeMillis()).coerceAtLeast(0))
            if (work.value != timer) return@launch
            work.value = null
            if (settings.value.vibrateOnRestEnd) c.haptics.restFinished()
            session.value?.sets?.firstOrNull { it.id == timer.setId }?.takeIf { !it.completed }?.let { toggle(it) }
        }
    }

    fun adjustTimer(deltaSeconds: Int) = launch {
        val t = timer.value ?: return@launch
        if (!t.isRest) {
            val updated = t.copy(
                endsAt = (t.endsAt + deltaSeconds * 1000L).coerceAtLeast(System.currentTimeMillis() + 1000),
                totalSeconds = (t.totalSeconds + deltaSeconds).coerceAtLeast(1),
            )
            work.value = updated
            scheduleWorkCompletion(updated)
            return@launch
        }
        if (t.paused) {
            val total = (t.totalSeconds + deltaSeconds).coerceAtLeast(1)
            val remaining = ((t.pausedRemainingMs ?: 0) + deltaSeconds * 1000L).coerceAtLeast(1000)
            c.sessions.setRest(sessionId, null, total, remaining)
        }
        else c.restTimer.adjust(sessionId, t.endsAt, t.totalSeconds, deltaSeconds, t.label)
    }

    fun togglePause() = launch {
        val t = timer.value?.takeIf { it.isRest } ?: return@launch
        if (t.paused) c.restTimer.resume(sessionId, t.pausedRemainingMs ?: 0, t.totalSeconds, t.label)
        else c.restTimer.pause(sessionId, t.endsAt, t.totalSeconds)
    }

    fun stopTimer() = launch {
        if (work.value != null) { workJob?.cancel(); work.value = null }
        else c.restTimer.stop(sessionId)
    }

    fun addSet(last: SetLogEntity) = launch { c.sessions.addSet(last) }
    fun deleteSet(set: SetLogEntity) = launch { c.sessions.deleteSet(set) }
    fun removeExercise(order: Int) = launch { c.sessions.removeExercise(sessionId, order) }
    fun setSkipped(order: Int, skipped: Boolean) = launch { c.sessions.setSkipped(sessionId, order, skipped) }
    fun repeat(order: Int) = launch { c.sessions.repeatExercise(sessionId, order) }

    fun addExercises(ids: List<String>, origin: SetOrigin) = launch {
        val byId = exercises.value
        c.sessions.addExercises(sessionId, ids.mapNotNull { byId[it] }, settings.value.defaultRestSeconds, origin)
    }

    fun replace(order: Int, replacement: ExerciseEntity) = launch {
        c.sessions.replaceExercise(sessionId, order, replacement, settings.value.defaultRestSeconds)
    }

    fun replacementsFor(exerciseId: String): List<Replacement> {
        val target = exercises.value[exerciseId] ?: return emptyList()
        return Replacements.rank(target, allExercises.value)
    }

    suspend fun finish(notes: String) {
        workJob?.cancel()
        work.value = null
        c.restTimer.cancelAlerts()
        c.sessions.finish(sessionId, notes)
        c.health.onWorkoutFinished(sessionId)
    }

    suspend fun delete() {
        workJob?.cancel()
        work.value = null
        if (session.first()?.session?.finishedAt == null) c.restTimer.cancelAlerts()
        c.sessions.delete(sessionId)
    }
}
