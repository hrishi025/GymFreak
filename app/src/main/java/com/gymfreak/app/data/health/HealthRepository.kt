package com.gymfreak.app.data.health

import android.content.Context
import android.net.Uri
import android.util.Xml
import androidx.room.withTransaction
import com.gymfreak.app.data.db.AppDatabase
import com.gymfreak.app.data.db.HealthSource
import com.gymfreak.app.data.db.SettingEntity
import com.gymfreak.app.domain.ProgramCalendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.InputStream
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.zip.ZipInputStream

/** One day of health data, merged across sources (the best value of each metric wins). */
data class DayHealth(val epochDay: Long, val steps: Long?, val activeKcal: Double?, val restingHr: Int?, val avgHr: Int?, val maxHr: Int?)

sealed interface ImportState {
    data object Idle : ImportState
    data class Running(val records: Int) : ImportState
    data class Done(val days: Int, val workouts: Int, val matchedSessions: Int) : ImportState
    data class Failed(val message: String) : ImportState
}

sealed interface SyncState {
    data object Idle : SyncState
    data object Running : SyncState
    data class Done(val at: Long, val days: Int, val workouts: Int) : SyncState
    data class Failed(val message: String) : SyncState
}

class HealthRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val scope: CoroutineScope,
) {
    val connect = HealthConnectManager(context)
    private val dao = db.healthDao()

    private val _import = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState = _import.asStateFlow()
    private val _sync = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState = _sync.asStateFlow()
    private val _granted = MutableStateFlow<Set<String>>(emptySet())
    val granted = _granted.asStateFlow()

    fun observeDays(fromDay: Long): Flow<List<DayHealth>> = dao.observeDaily(fromDay).map { rows ->
        rows.groupBy { it.epochDay }.map { (day, list) ->
            DayHealth(
                epochDay = day,
                steps = list.mapNotNull { it.steps }.maxOrNull(),
                activeKcal = list.mapNotNull { it.activeKcal }.maxOrNull(),
                restingHr = list.mapNotNull { it.restingHr }.minOrNull(),
                avgHr = list.mapNotNull { it.avgHr }.maxOrNull(),
                maxHr = list.mapNotNull { it.maxHr }.maxOrNull(),
            )
        }.sortedBy { it.epochDay }
    }

    fun observeWorkouts() = dao.observeWorkouts()
    fun observeDayCount(source: HealthSource) = dao.observeDayCount(source)

    // ---------- Apple Health ----------

    fun importAppleHealth(uri: Uri) {
        if (_import.value is ImportState.Running) return
        _import.value = ImportState.Running(0)
        scope.launch(Dispatchers.Default) {
            _import.value = runCatching { doImport(uri) }.getOrElse { ImportState.Failed(it.message ?: "Could not read the export") }
        }
    }

    private suspend fun doImport(uri: Uri): ImportState {
        val windows = db.sessionDao().allSessions().mapNotNull { s -> s.finishedAt?.let { SessionWindow(s.id, s.startedAt, it) } }
        val result = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)!!.use { raw ->
                val input = BufferedInputStream(raw, 1 shl 16)
                val xml = openExportXml(input) ?: error("export.xml not found. Pick the export.zip from the Health app.")
                val parser = Xml.newPullParser().apply {
                    setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                    setInput(xml, "UTF-8")
                }
                AppleHealthParser(windows).parse(parser) { _import.value = ImportState.Running(it) }
            }
        }
        db.withTransaction {
            dao.upsertDaily(result.days)
            dao.upsertWorkouts(result.workouts)
            result.sessions.forEach { (id, h) ->
                db.sessionDao().getSession(id)?.let { s -> db.sessionDao().updateSession(s.copy(avgHr = h.avgHr ?: s.avgHr, maxHr = h.maxHr ?: s.maxHr, kcal = h.kcal ?: s.kcal)) }
            }
            db.settingsDao().put(SettingEntity(KEY_APPLE_IMPORT, System.currentTimeMillis().toString()))
        }
        return ImportState.Done(result.days.size, result.workouts.size, result.sessions.size)
    }

    /** Accepts either the export.zip or an already-extracted export.xml. */
    private fun openExportXml(input: BufferedInputStream): InputStream? {
        input.mark(4)
        val zip = input.read() == 'P'.code && input.read() == 'K'.code
        input.reset()
        if (!zip) return input
        val stream = ZipInputStream(input)
        while (true) {
            val entry = stream.nextEntry ?: return null
            if (!entry.isDirectory && entry.name.endsWith("export.xml") && !entry.name.endsWith("cda.xml")) return stream
        }
    }

    // ---------- Health Connect ----------

    suspend fun refreshPermissions(): Set<String> = runCatching { connect.granted() }.getOrDefault(emptySet()).also { _granted.value = it }

    /** Pulls the last 30 days from Health Connect and pushes finished GymFreak workouts back. */
    fun syncHealthConnect() {
        if (_sync.value == SyncState.Running) return
        scope.launch(Dispatchers.IO) {
            val granted = refreshPermissions()
            if (granted.isEmpty()) { _sync.value = SyncState.Idle; return@launch }
            _sync.value = SyncState.Running
            _sync.value = runCatching { doSync(granted) }.getOrElse { SyncState.Failed(it.message ?: "Sync failed") }
        }
    }

    /** Called when a workout is finished: write it to Health Connect and attach heart rate. */
    fun onWorkoutFinished(sessionId: Long) {
        scope.launch(Dispatchers.IO) {
            val granted = refreshPermissions()
            if (granted.isEmpty()) return@launch
            runCatching {
                val s = db.sessionDao().getSession(sessionId) ?: return@runCatching
                connect.writeSessions(granted, listOf(s))
                attachStats(granted, listOf(s))
            }
        }
    }

    private suspend fun doSync(granted: Set<String>): SyncState {
        val since = Instant.now().minus(30, ChronoUnit.DAYS)
        val days = connect.readDaily(granted, 30)
        val workouts = connect.readWorkouts(granted, since)
        val sessions = db.sessionDao().finishedSince(since.toEpochMilli())
        connect.writeSessions(granted, sessions)
        attachStats(granted, sessions)
        db.withTransaction {
            dao.upsertDaily(days)
            dao.upsertWorkouts(workouts)
            db.settingsDao().put(SettingEntity(KEY_HC_SYNC, System.currentTimeMillis().toString()))
        }
        return SyncState.Done(System.currentTimeMillis(), days.size, workouts.size)
    }

    private suspend fun attachStats(granted: Set<String>, sessions: List<com.gymfreak.app.data.db.SessionEntity>) {
        sessions.forEach { s ->
            val end = s.finishedAt ?: return@forEach
            val h = connect.windowStats(granted, Instant.ofEpochMilli(s.startedAt), Instant.ofEpochMilli(end))
            if (h.avgHr != null || h.kcal != null) {
                db.sessionDao().updateSession(s.copy(avgHr = h.avgHr ?: s.avgHr, maxHr = h.maxHr ?: s.maxHr, kcal = h.kcal ?: s.kcal))
            }
        }
    }

    fun today(days: List<DayHealth>): DayHealth? = days.firstOrNull { it.epochDay == ProgramCalendar.todayEpochDay() }

    companion object {
        const val KEY_HC_SYNC = "health_connect_last_sync"
        const val KEY_APPLE_IMPORT = "apple_health_last_import"
    }
}
