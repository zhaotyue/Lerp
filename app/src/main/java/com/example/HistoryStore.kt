package com.example

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CalcRecord(
    val timestamp: String,
    val solvedKey: String,
    val x0: Double,
    val xc: Double,
    val x1: Double,
    val y0: Double,
    val yc: Double,
    val y1: Double
) {
    fun solvedValueString(): String = when (solvedKey) {
        ParamKey.X0.label -> LerpSolver.formatNumber(x0)
        ParamKey.XC.label -> LerpSolver.formatNumber(xc)
        ParamKey.X1.label -> LerpSolver.formatNumber(x1)
        ParamKey.Y0.label -> LerpSolver.formatNumber(y0)
        ParamKey.YC.label -> LerpSolver.formatNumber(yc)
        ParamKey.Y1.label -> LerpSolver.formatNumber(y1)
        else -> ""
    }
}

/**
 * 基于 SharedPreferences + org.json 的零依赖历史记录存储。
 * 保持与原 zhaotyue/lerp 相同的键名以兼容已有数据。
 */
class HistoryStore(context: Context) {

    companion object {
        const val MAX_HISTORY_COUNT = 30
        private const val PREFS_NAME = "interp_calc_prefs"
        private const val KEY_HISTORY = "history_records_v1"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): MutableList<CalcRecord> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return mutableListOf()
        val result = mutableListOf<CalcRecord>()
        return try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                result.add(
                    CalcRecord(
                        timestamp = obj.optString("t", ""),
                        solvedKey = obj.optString("k", ""),
                        x0 = obj.getDouble("x0"),
                        xc = obj.getDouble("xc"),
                        x1 = obj.getDouble("x1"),
                        y0 = obj.getDouble("y0"),
                        yc = obj.getDouble("yc"),
                        y1 = obj.getDouble("y1")
                    )
                )
            }
            result
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    fun save(records: List<CalcRecord>) {
        val array = JSONArray()
        for (item in records) {
            val obj = JSONObject().apply {
                put("t", item.timestamp)
                put("k", item.solvedKey)
                put("x0", item.x0)
                put("xc", item.xc)
                put("x1", item.x1)
                put("y0", item.y0)
                put("yc", item.yc)
                put("y1", item.y1)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }
}
