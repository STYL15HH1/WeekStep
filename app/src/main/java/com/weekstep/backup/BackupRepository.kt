package com.weekstep.backup

import androidx.room.withTransaction
import com.weekstep.data.*
import kotlinx.coroutines.flow.first

enum class ImportMode { MERGE, REPLACE }
data class ImportPreview(val activityAdds: Int, val activitySkips: Int, val activityConflicts: Int, val goalAdds: Int, val goalSkips: Int, val goalConflicts: Int, val existingActivities: Int, val existingGoals: Int, val revision: String)
class BackupRepository(private val db: WeekStepDatabase, private val preferences: PreferencesRepository, private val activeWorkout: () -> Boolean) {
    suspend fun export(): BackupDocument {
        val settings=preferences.settings.first()
        return db.withTransaction {
        // Activities are saved only on finalization; live session tables and pairing are never serialized.
        BackupDocument(activities=db.dao().activities(),goals=db.dao().goals(),preferences=db.dao().portableSettings()?.preferences() ?: settings)
    }
    }
    private fun revision(rows: List<ActivityEntry>, goals: List<WeeklyGoal>, settings: PortableSettings?) = java.security.MessageDigest.getInstance("SHA-256").digest((rows.toString()+goals.toString()+settings.toString()).toByteArray()).joinToString("") { "%02x".format(it) }
    private fun same(a: ActivityEntry,b: ActivityEntry)=a.copy(id=0,portableId=b.portableId)==b.copy(id=0)
    private class RecordIndex(rows: List<ActivityEntry>) {
        private val ids=rows.associateBy { BackupCodec.identity(it.portableId) }.toMutableMap()
        private val sessions=rows.filter { it.sourceSessionId != null }.associateBy { it.sourceSessionId!! }.toMutableMap()
        fun matches(a: ActivityEntry)=listOfNotNull(ids[BackupCodec.identity(a.portableId)],a.sourceSessionId?.let { sessions[it] }).distinctBy { it.portableId }
        fun add(a: ActivityEntry) { ids[BackupCodec.identity(a.portableId)]=a; a.sourceSessionId?.let { sessions[it]=a } }
    }
    suspend fun preview(doc: BackupDocument): ImportPreview = db.withTransaction {
        BackupCodec.validate(doc)
        val rows=db.dao().activities(); val goals=db.dao().goals().associateBy { it.weekStartEpochDay }
        val index=RecordIndex(rows)
        val matched=doc.activities.map { a -> a to index.matches(a) }
        ImportPreview(matched.count { it.second.isEmpty() },matched.count { (a,m) -> m.size==1 && same(a,m.single()) },matched.count { (a,m) -> m.isNotEmpty() && (m.size!=1 || !same(a,m.single())) },
            doc.goals.count { it.weekStartEpochDay !in goals },doc.goals.count { goals[it.weekStartEpochDay]==it },doc.goals.count { it.weekStartEpochDay in goals && goals[it.weekStartEpochDay]!=it },rows.size,goals.size,revision(rows,db.dao().goals(),db.dao().portableSettings()))
    }
    suspend fun apply(doc: BackupDocument, mode: ImportMode, expectedRevision: String? = null) {
        BackupCodec.validate(doc)
        db.withTransaction {
            check(!activeWorkout() && db.dao().unfinishedSessions()==0) { "Workout active" }
            val dao=db.dao()
            check(expectedRevision == null || expectedRevision == revision(dao.activities(),dao.goals(),dao.portableSettings())) { "Library changed; preview again" }
            if(mode==ImportMode.REPLACE) {
                dao.clearActivities(); dao.clearGoals()
                doc.activities.forEach { dao.insert(it.copy(id=0)) }; doc.goals.forEach { dao.setGoal(it) }
                dao.setPortableSettings(PortableSettings.from(doc.preferences))
            } else {
                val index=RecordIndex(dao.activities()); val goals=dao.goals().map { it.weekStartEpochDay }.toMutableSet()
                doc.activities.forEach { a -> if(index.matches(a).isEmpty()) { dao.insert(a.copy(id=0)); index.add(a) } }
                doc.goals.forEach { if(goals.add(it.weekStartEpochDay)) dao.setGoal(it) }
                // Merge never replaces local preferences, record versions or goal targets.
            }
        }
    }
}
