package com.weekstep.ui

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import com.weekstep.data.AppLanguage
import java.text.NumberFormat
import java.util.Locale

fun Context.localized(language: AppLanguage): Context {
    return createConfigurationContext(resources.configuration.withLanguage(language))
}
fun Configuration.withLanguage(language: AppLanguage): Configuration {
    val locale = if (language == AppLanguage.SYSTEM) Resources.getSystem().configuration.locales[0] else Locale.forLanguageTag(language.tag)
    return Configuration(this).apply { setLocale(locale) }
}
fun Context.distance(meters: Long): String = NumberFormat.getNumberInstance(resources.configuration.locales[0]).apply {
    maximumFractionDigits = 3
    isGroupingUsed = false
}.format(meters / 1000.0)
