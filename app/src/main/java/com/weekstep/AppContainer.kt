package com.weekstep

import android.content.Context
import androidx.room.Room
import com.weekstep.data.*
import com.weekstep.treadmill.data.*
import com.weekstep.widget.WeekStepWidget
import androidx.glance.appwidget.updateAll

class AppContainer(context: Context) {
    val database = Room.databaseBuilder(context, WeekStepDatabase::class.java, "weekstep.db").addMigrations(WeekStepDatabase.MIGRATION_1_2, WeekStepDatabase.MIGRATION_2_3, WeekStepDatabase.MIGRATION_3_4).build()
    val activities = ActivityRepository(database.dao())
    val goals = GoalRepository(database.dao())
    val preferences = PreferencesRepository(context, database.dao())
    val backups by lazy { com.weekstep.backup.BackupRepository(database, preferences) { treadmills.connection.value.state !in setOf(com.weekstep.treadmill.protocol.ConnectionState.DISCONNECTED, com.weekstep.treadmill.protocol.ConnectionState.ERROR) } }
    val treadmills by lazy { TreadmillRepository(context.applicationContext, TreadmillSessionRepository(database), refreshWidgets = {
        WeekStepWidget().updateAll(context.applicationContext)
    }, rememberDevice = preferences::rememberTreadmill) }
}
