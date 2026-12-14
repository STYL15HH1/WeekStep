package com.weekstep.backup

import android.util.JsonReader
import android.util.JsonToken
import com.weekstep.BuildConfig
import com.weekstep.data.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.StringReader
import java.time.Instant
import java.time.LocalDate
import java.time.DayOfWeek

data class BackupDocument(val appVersion: String = BuildConfig.VERSION_NAME, val exportedAt: String = Instant.now().toString(),
    val activities: List<ActivityEntry>, val goals: List<WeeklyGoal>, val preferences: AppPreferences)

/** A portable schema, deliberately independent of Room IDs and treadmill session tables. */
object BackupCodec {
    fun identity(id: String) = id.replace("-", "").lowercase(java.util.Locale.ROOT)
    const val MAX_BYTES = 10 * 1024 * 1024
    fun read(stream: InputStream): BackupDocument {
        val bytes = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while(true) { val n=stream.read(buffer); if(n < 0) break; require(bytes.size()+n <= MAX_BYTES); bytes.write(buffer,0,n) }
        val decoder=Charsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
        return decode(decoder.decode(java.nio.ByteBuffer.wrap(bytes.toByteArray())).toString())
    }
    fun validate(doc: BackupDocument) {
        require(doc.appVersion.length in 1..80); Instant.parse(doc.exportedAt)
        require(doc.activities.size <= 50000 && doc.goals.size <= 10000)
        val earliest=LocalDate.of(1900,1,1).toEpochDay(); val today=LocalDate.now().toEpochDay()
        require(doc.activities.map { identity(it.portableId) }.distinct().size == doc.activities.size)
        val sessions=doc.activities.mapNotNull { it.sourceSessionId }; require(sessions.distinct().size == sessions.size)
        doc.activities.forEach { a ->
            require(a.portableId.matches(Regex("[0-9a-fA-F]{32}|[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")))
            require(a.type in setOf("WALKING","RUNNING") && a.source in setOf("MANUAL","TREADMILL"))
            require(a.distanceMeters in 1..1000000 && a.epochDay in earliest..today)
            require(a.durationMillis == null || a.durationMillis in 0..3599999000L)
            require(a.caloriesKcal == null || a.caloriesKcal in 0..9999999L)
            require(a.startedAtMillis == null || a.startedAtMillis in 0..253402300799999L)
            require(a.endedAtMillis == null || a.endedAtMillis in 0..253402300799999L)
            require(a.startedAtMillis == null || a.endedAtMillis == null || a.endedAtMillis >= a.startedAtMillis)
            require(a.deviceProfile == null || a.deviceProfile.matches(Regex("[A-Za-z0-9_-]{1,64}")))
            require(a.sourceSessionId == null || a.sourceSessionId.matches(Regex("[A-Za-z0-9_-]{1,128}")))
            require(a.source != "MANUAL" || (a.sourceSessionId == null && a.deviceProfile == null))
            require(a.source != "TREADMILL" || (a.sourceSessionId != null && a.deviceProfile != null))
        }
        require(doc.goals.map { it.weekStartEpochDay }.distinct().size == doc.goals.size)
        doc.goals.forEach { g -> require(g.targetMeters in 1..1000000 && g.weekStartEpochDay in earliest..LocalDate.now().plusYears(10).toEpochDay()); require(LocalDate.ofEpochDay(g.weekStartEpochDay).dayOfWeek == DayOfWeek.MONDAY) }
        doc.preferences.dismissedGoalWeek?.let { require(it in earliest..LocalDate.now().plusYears(10).toEpochDay()); require(LocalDate.ofEpochDay(it).dayOfWeek == DayOfWeek.MONDAY) }
    }
    fun encode(doc: BackupDocument): String {
        validate(doc)
        fun obj(vararg pairs: Pair<String,Any?>)=JSONObject().apply { pairs.forEach { (k,v) -> put(k,v ?: JSONObject.NULL) } }
        return obj("schemaVersion" to 1, "appVersion" to doc.appVersion, "exportedAt" to doc.exportedAt,
            "activities" to JSONArray(doc.activities.map { a -> obj("id" to a.portableId,"type" to a.type,"date" to LocalDate.ofEpochDay(a.epochDay).toString(),"distanceMeters" to a.distanceMeters,
                "source" to a.source,"deviceProfile" to a.deviceProfile,"sourceSessionId" to a.sourceSessionId,"durationMillis" to a.durationMillis,"caloriesKcal" to a.caloriesKcal,"startedAtMillis" to a.startedAtMillis,"endedAtMillis" to a.endedAtMillis) }),
            "goals" to JSONArray(doc.goals.map { obj("weekStart" to LocalDate.ofEpochDay(it.weekStartEpochDay).toString(),"targetMeters" to it.targetMeters) }),
            "preferences" to obj("language" to doc.preferences.language.name,"widgetFields" to JSONArray(doc.preferences.widgetFields.map { it.name }.sorted()),"suggestions" to doc.preferences.suggestions,"dismissedGoalWeek" to doc.preferences.dismissedGoalWeek?.let { LocalDate.ofEpochDay(it).toString() })
        ).toString(2).also { require(it.toByteArray(Charsets.UTF_8).size <= MAX_BYTES) }
    }
    fun decode(text: String): BackupDocument {
        require(text.length <= MAX_BYTES && text.toByteArray(Charsets.UTF_8).size <= MAX_BYTES)
        val reader=JsonReader(StringReader(text)).apply { isLenient=false }
        fun value(depth: Int): Any? {
            require(depth <= 8)
            return when(reader.peek()) {
                JsonToken.BEGIN_OBJECT -> { reader.beginObject(); val map=linkedMapOf<String,Any?>(); while(reader.hasNext()) { val key=reader.nextName(); require(!map.containsKey(key)); map[key]=value(depth+1) }; reader.endObject(); map }
                JsonToken.BEGIN_ARRAY -> { reader.beginArray(); val list=mutableListOf<Any?>(); while(reader.hasNext()) { require(list.size < 50000); list.add(value(depth+1)) }; reader.endArray(); list }
                JsonToken.STRING -> reader.nextString().also { require(it.length <= 256) }
                JsonToken.NUMBER -> reader.nextString().also { require(it.matches(Regex("-?(0|[1-9][0-9]*)"))) }.toLong()
                JsonToken.BOOLEAN -> reader.nextBoolean()
                JsonToken.NULL -> { reader.nextNull(); null }
                else -> error("Invalid JSON")
            }
        }
        @Suppress("UNCHECKED_CAST") fun obj(v: Any?) = v as? Map<String,Any?> ?: error("Expected object")
        fun Map<String,Any?>.keysExactly(vararg names: String) { require(keys == names.toSet()) }
        fun Map<String,Any?>.string(k: String)=this[k] as? String ?: error("Expected string")
        fun Map<String,Any?>.number(k: String)=this[k] as? Long ?: error("Expected integer")
        fun Map<String,Any?>.nullableLong(k: String)=this[k]?.let { it as? Long ?: error("Expected nullable integer") }
        fun Map<String,Any?>.nullableString(k: String)=this[k]?.let { it as? String ?: error("Expected nullable string") }
        val root=reader.use { val v=obj(value(0)); require(reader.peek()==JsonToken.END_DOCUMENT); v }
        root.keysExactly("schemaVersion","appVersion","exportedAt","activities","goals","preferences")
        require(root.number("schemaVersion")==1L)
        val activities=(root["activities"] as? List<*> ?: error("Expected activities")).map { v ->
            val a=obj(v); a.keysExactly("id","type","date","distanceMeters","source","deviceProfile","sourceSessionId","durationMillis","caloriesKcal","startedAtMillis","endedAtMillis")
            ActivityEntry(type=a.string("type"),distanceMeters=a.number("distanceMeters"),epochDay=LocalDate.parse(a.string("date")).toEpochDay(),source=a.string("source"),deviceProfile=a.nullableString("deviceProfile"),sourceSessionId=a.nullableString("sourceSessionId"),durationMillis=a.nullableLong("durationMillis"),caloriesKcal=a.nullableLong("caloriesKcal"),startedAtMillis=a.nullableLong("startedAtMillis"),endedAtMillis=a.nullableLong("endedAtMillis"),portableId=a.string("id"))
        }
        val goals=(root["goals"] as? List<*> ?: error("Expected goals")).map { v -> val g=obj(v); g.keysExactly("weekStart","targetMeters"); WeeklyGoal(LocalDate.parse(g.string("weekStart")).toEpochDay(),g.number("targetMeters")) }
        val p=obj(root["preferences"]); p.keysExactly("language","widgetFields","suggestions","dismissedGoalWeek")
        val fields=(p["widgetFields"] as? List<*> ?: error("Expected fields")).map { WidgetField.valueOf(it as? String ?: error("Expected field")) }; require(fields.distinct().size == fields.size)
        val prefs=AppPreferences(AppLanguage.valueOf(p.string("language")),fields.toSet(),p["suggestions"] as? Boolean ?: error("Expected boolean"),p.nullableString("dismissedGoalWeek")?.let { LocalDate.parse(it).toEpochDay() })
        return BackupDocument(root.string("appVersion"),root.string("exportedAt"),activities,goals,prefs).also(::validate)
    }
}
