package com.weekstep.data

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class PreferencesTest {
    @Test fun concurrentPortablePreferenceChangesDoNotOverwriteEachOther() = runTest {
        val context=ApplicationProvider.getApplicationContext<android.content.Context>()
        val db=androidx.room.Room.inMemoryDatabaseBuilder(context,WeekStepDatabase::class.java).build()
        try {
            val first=PreferencesRepository(context,db.dao()); val second=PreferencesRepository(context,db.dao())
            repeat(10) {
                db.dao().setPortableSettings(PortableSettings.from(AppPreferences()))
                listOf(async { first.setLanguage(AppLanguage.POLISH) },async { second.setWidgetFields(WidgetPreset.MINIMAL.fields) }).awaitAll()
                val prefs=first.settings.first()
                assertEquals(AppLanguage.POLISH,prefs.language)
                assertTrue(prefs.widgetFields.isEmpty())
            }
        } finally { db.close() }
    }
    @Test fun homeTreadmillSurvivesRepositoryRecreation() = runTest {
        val repository = PreferencesRepository(ApplicationProvider.getApplicationContext())
        val original = repository.homeTreadmill.first()
        try {
            val device = com.weekstep.treadmill.domain.TreadmillDevice("test-device", "PitPat-T01", setOf("service"))
            repository.rememberTreadmill(device)
            assertEquals(device, PreferencesRepository(ApplicationProvider.getApplicationContext()).homeTreadmill.first())
        } finally { repository.rememberTreadmill(original) }
    }
    @Test fun languageAndWidgetChoicesPersist() = runTest {
        val repository = PreferencesRepository(ApplicationProvider.getApplicationContext())
        val original = repository.settings.first()
        try {
            repository.setLanguage(AppLanguage.POLISH)
            repository.setWidgetFields(WidgetPreset.MINIMAL.fields)
            repository.setSuggestions(true)
            val restored = PreferencesRepository(ApplicationProvider.getApplicationContext()).settings.first()
            assertEquals(AppLanguage.POLISH, restored.language)
            assertTrue(restored.widgetFields.isEmpty())
            assertTrue(restored.suggestions)
        } finally {
            repository.setLanguage(original.language)
            repository.setWidgetFields(original.widgetFields)
            repository.setSuggestions(original.suggestions)
        }
    }
}
