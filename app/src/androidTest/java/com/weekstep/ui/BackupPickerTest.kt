package com.weekstep.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.core.app.ActivityOptionsCompat
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.weekstep.WeekStepApplication
import com.weekstep.backup.*
import com.weekstep.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.LocalDate

class BackupPickerTest {
    @get:Rule val compose=createComposeRule()
    @Test fun pickerCancellationExportPreviewMergeAndReadFailure() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val container=(context.applicationContext as WeekStepApplication).container
        var refreshes=0
        val model=WeekStepViewModel(container) { refreshes++ }
        val file=File(context.cacheDir,"picker-test.json")
        var result: Uri?=null
        val owner=object: ActivityResultRegistryOwner {
            override val activityResultRegistry=object: ActivityResultRegistry() {
                override fun <I,O> onLaunch(requestCode: Int,contract: ActivityResultContract<I,O>,input:I,options:ActivityOptionsCompat?) {
                    dispatchResult(requestCode,if(result==null) Activity.RESULT_CANCELED else Activity.RESULT_OK, result?.let { Intent().setData(it) })
                }
            }
        }
        try {
            runBlocking { container.database.clearAllTables() }
            compose.setContent {
                val config=LocalConfiguration.current.withLanguage(AppLanguage.ENGLISH)
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner,LocalContext provides LocalContext.current.createConfigurationContext(config),LocalConfiguration provides config) {
                    WeekStepTheme { BackupSettings(model,false) }
                }
            }
            compose.onNodeWithText("Import data").performClick()
            assertNull(model.backupState.value.preview)
            assertEquals(0,refreshes)
            runBlocking { container.activities.save(ActivityEntry(type="WALKING",distanceMeters=1500,epochDay=LocalDate.now().toEpochDay())) }
            result=Uri.fromFile(file)
            compose.onNodeWithText("Export data").performClick()
            compose.waitUntil(10000) { model.backupState.value.message==com.weekstep.R.string.backup_exported }
            assertEquals(1,BackupCodec.decode(file.readText()).activities.size)
            runBlocking { container.database.dao().clearActivities() }
            compose.onNodeWithText("Import data").performClick()
            compose.waitUntil(10000) { model.backupState.value.preview!=null }
            runBlocking { assertTrue(container.database.dao().activities().isEmpty()) }
            compose.onNodeWithText("Merge data").performClick()
            compose.waitUntil(10000) { model.backupState.value.message==com.weekstep.R.string.backup_imported }
            runBlocking { assertEquals(1,container.database.dao().activities().size) }
            assertEquals(1,refreshes)
            result=Uri.fromFile(File(context.cacheDir,"missing-backup.json"))
            compose.onNodeWithText("Import data").performClick()
            compose.waitUntil(10000) { model.backupState.value.message==com.weekstep.R.string.backup_failed }
            runBlocking { assertEquals(1,container.database.dao().activities().size) }
        } finally { runBlocking { container.database.clearAllTables() }; file.delete() }
    }
}
