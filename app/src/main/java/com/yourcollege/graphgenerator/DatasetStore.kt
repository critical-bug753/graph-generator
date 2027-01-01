package com.yourcollege.graphgenerator

import android.content.Context

/**
 * Lightweight local persistence for named engineering datasets (with timestamps & tags),
 * pure-Kotlin JSON backup/restore (datasets + high scores), and user theme preference.
 * Zero extra database dependencies and fully unit-testable on the JVM.
 */
object DatasetStore {
    private const val PREFS_DATASETS = "saved_datasets"
    private const val PREFS_META = "saved_datasets_meta"
    private const val PREFS_SETTINGS = "app_settings"
    private const val PREFS_SCORES = "graph_game_scores"
    private const val KEY_DARK_THEME = "dark_theme"
    private const val KEY_PREFIX = "ds_"
    private const val KEY_META_PREFIX = "meta_"

    data class DatasetRecord(
        val name: String,
        val csv: String,
        val updatedAt: Long = 0L,
        val tag: String = ""
    )

    data class BackupPayload(
        val records: List<DatasetRecord>,
        val highScores: Map<Int, Int>
    )

    fun loadDarkTheme(context: Context, defaultValue: Boolean = true): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
            .getBoolean(KEY_DARK_THEME, defaultValue)

    fun saveDarkTheme(context: Context, isDark: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_THEME, isDark)
            .apply()
    }

    fun listNames(context: Context): List<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_DATASETS, Context.MODE_PRIVATE)
        return prefs.all.keys
            .filter { it.startsWith(KEY_PREFIX) }
            .map { it.removePrefix(KEY_PREFIX) }
            .sorted()
    }

    fun listRecords(context: Context, query: String = ""): List<DatasetRecord> {
        val app = context.applicationContext
        val dataPrefs = app.getSharedPreferences(PREFS_DATASETS, Context.MODE_PRIVATE)
        val metaPrefs = app.getSharedPreferences(PREFS_META, Context.MODE_PRIVATE)
        val q = query.trim().lowercase()
        return dataPrefs.all.keys
            .filter { it.startsWith(KEY_PREFIX) }
            .map { key ->
                val name = key.removePrefix(KEY_PREFIX)
                val csv = dataPrefs.getString(key, "").orEmpty()
                val rawMeta = metaPrefs.getString(KEY_META_PREFIX + name, null)
                var ts = 0L
                var tag = ""
                if (rawMeta != null) {
                    val obj = parseJson(rawMeta) as? Map<*, *>
                    ts = (obj?.get("updatedAt") as? Number)?.toLong() ?: 0L
                    tag = obj?.get("tag") as? String ?: ""
                }
                DatasetRecord(name = name, csv = csv, updatedAt = ts, tag = tag)
            }
            .filter { rec ->
                q.isEmpty() || rec.name.lowercase().contains(q) || rec.tag.lowercase().contains(q)
            }
            .sortedWith(compareByDescending<DatasetRecord> { it.updatedAt }.thenBy { it.name.lowercase() })
    }

    fun save(context: Context, name: String, csv: String, tag: String = ""): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return false
        val app = context.applicationContext
        app.getSharedPreferences(PREFS_DATASETS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PREFIX + clean, csv)
            .apply()
        val metaJson = """{"updatedAt":${System.currentTimeMillis()},"tag":${jsonString(tag.trim())}}"""
        app.getSharedPreferences(PREFS_META, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_META_PREFIX + clean, metaJson)
            .apply()
        return true
    }

    fun load(context: Context, name: String): String? =
        context.applicationContext
            .getSharedPreferences(PREFS_DATASETS, Context.MODE_PRIVATE)
            .getString(KEY_PREFIX + name.trim(), null)

    fun delete(context: Context, name: String) {
        val clean = name.trim()
        val app = context.applicationContext
        app.getSharedPreferences(PREFS_DATASETS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PREFIX + clean)
            .apply()
        app.getSharedPreferences(PREFS_META, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_META_PREFIX + clean)
            .apply()
    }

    /** Pure-Kotlin JSON backup serializer (unit-testable without Android Context). */
    fun encodeBackupJson(records: List<DatasetRecord>, highScores: Map<Int, Int>): String {
        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("""  "version": 1,""")
        sb.appendLine("""  "exportedAt": ${System.currentTimeMillis()},""")
        sb.appendLine("""  "datasets": [""")
        records.forEachIndexed { idx, rec ->
            val comma = if (idx < records.lastIndex) "," else ""
            sb.appendLine(
                """    {"name":${jsonString(rec.name)},"csv":${jsonString(rec.csv)},"updatedAt":${rec.updatedAt},"tag":${jsonString(rec.tag)}}$comma"""
            )
        }
        sb.appendLine("  ],")
        val scoreEntries = highScores.entries.toList()
        sb.append("  \"highScores\": {")
        scoreEntries.forEachIndexed { idx, (lvl, score) ->
            if (idx > 0) sb.append(", ")
            sb.append("\"$lvl\": $score")
        }
        sb.appendLine("}")
        sb.append("}")
        return sb.toString()
    }

    /** Pure-Kotlin JSON backup parser (unit-testable without Android Context). */
    fun decodeBackupJson(json: String): BackupPayload? = runCatching {
        val root = parseJson(json) as? Map<*, *> ?: return null
        val records = mutableListOf<DatasetRecord>()
        val dsArr = root["datasets"] as? List<*>
        dsArr?.forEach { item ->
            val obj = item as? Map<*, *> ?: return@forEach
            val name = (obj["name"] as? String)?.trim().orEmpty()
            val csv = (obj["csv"] as? String).orEmpty()
            if (name.isNotEmpty() && csv.isNotEmpty()) {
                records.add(
                    DatasetRecord(
                        name = name,
                        csv = csv,
                        updatedAt = (obj["updatedAt"] as? Number)?.toLong() ?: 0L,
                        tag = (obj["tag"] as? String).orEmpty()
                    )
                )
            }
        }
        val scores = mutableMapOf<Int, Int>()
        val scObj = root["highScores"] as? Map<*, *>
        scObj?.forEach { (k, v) ->
            val lvl = (k as? String)?.toIntOrNull() ?: return@forEach
            val score = (v as? Number)?.toInt() ?: return@forEach
            scores[lvl] = score
        }
        BackupPayload(records, scores)
    }.getOrNull()

    fun exportBackupJson(context: Context): String {
        val records = listRecords(context)
        val scorePrefs = context.applicationContext.getSharedPreferences(PREFS_SCORES, Context.MODE_PRIVATE)
        val scores = mutableMapOf<Int, Int>()
        scorePrefs.all.forEach { (k, v) ->
            if (k.startsWith("best_lvl_") && v is Int && v > 0) {
                k.removePrefix("best_lvl_").toIntOrNull()?.let { scores[it] = v }
            }
        }
        return encodeBackupJson(records, scores)
    }

    fun importBackupJson(context: Context, json: String): Pair<Int, Int>? {
        val payload = decodeBackupJson(json) ?: return null
        val app = context.applicationContext
        payload.records.forEach { rec ->
            save(app, rec.name, rec.csv, rec.tag)
        }
        val scoreEditor = app.getSharedPreferences(PREFS_SCORES, Context.MODE_PRIVATE).edit()
        var scoreCount = 0
        payload.highScores.forEach { (lvl, score) ->
            if (score > 0) {
                scoreEditor.putInt("best_lvl_$lvl", score)
                scoreCount++
            }
        }
        scoreEditor.apply()
        return payload.records.size to scoreCount
    }

    private fun jsonString(value: String): String {
        val sb = StringBuilder("\"")
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(ch)
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun parseJson(input: String): Any? = JsonReader(input).parseValue().also {
        // Ensure no trailing junk
        val r = JsonReader(input)
        r.parseValue()
        r.skipWs()
        require(r.eof()) { "Unexpected trailing characters" }
    }

    private class JsonReader(private val s: String) {
        private var i = 0
        fun eof() = i >= s.length
        fun skipWs() { while (i < s.length && s[i].isWhitespace()) i++ }

        fun parseValue(): Any? {
            skipWs()
            require(i < s.length) { "Unexpected EOF" }
            return when (s[i]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expect("true"); true }
                'f' -> { expect("false"); false }
                'n' -> { expect("null"); null }
                else -> parseNumber()
            }
        }

        private fun expect(lit: String) {
            require(s.startsWith(lit, i)) { "Expected $lit at $i" }
            i += lit.length
        }

        private fun parseObject(): Map<String, Any?> {
            i++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (i < s.length && s[i] == '}') { i++; return map }
            while (true) {
                skipWs()
                val key = parseString()
                skipWs()
                require(i < s.length && s[i] == ':') { "Expected ':' at $i" }
                i++
                map[key] = parseValue()
                skipWs()
                if (i < s.length && s[i] == ',') { i++; continue }
                require(i < s.length && s[i] == '}') { "Expected '}' at $i" }
                i++
                return map
            }
        }

        private fun parseArray(): List<Any?> {
            i++ // '['
            val list = mutableListOf<Any?>()
            skipWs()
            if (i < s.length && s[i] == ']') { i++; return list }
            while (true) {
                list.add(parseValue())
                skipWs()
                if (i < s.length && s[i] == ',') { i++; continue }
                require(i < s.length && s[i] == ']') { "Expected ']' at $i" }
                i++
                return list
            }
        }

        private fun parseString(): String {
            require(i < s.length && s[i] == '"') { "Expected '\"' at $i" }
            i++
            val sb = StringBuilder()
            while (i < s.length) {
                val c = s[i++]
                when {
                    c == '"' -> return sb.toString()
                    c == '\\' -> {
                        require(i < s.length) { "Unterminated escape" }
                        when (val esc = s[i++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = s.substring(i, i + 4)
                                i += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = i
            if (i < s.length && s[i] == '-') i++
            while (i < s.length && s[i].isDigit()) i++
            var isFloat = false
            if (i < s.length && s[i] == '.') {
                isFloat = true; i++
                while (i < s.length && s[i].isDigit()) i++
            }
            if (i < s.length && (s[i] == 'e' || s[i] == 'E')) {
                isFloat = true; i++
                if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
                while (i < s.length && s[i].isDigit()) i++
            }
            val token = s.substring(start, i)
            require(token.isNotEmpty()) { "Invalid number at $start" }
            return if (isFloat) token.toDouble() else token.toLong()
        }
    }
}
