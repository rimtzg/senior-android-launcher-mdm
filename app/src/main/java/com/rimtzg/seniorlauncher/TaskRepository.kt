package com.rimtzg.seniorlauncher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SeniorTask(
    val id: Int,
    val title: String,
    val done: Boolean
)

/**
 * Persistencia local para la lista de tareas del adulto mayor en SharedPreferences.
 */
object TaskRepository {

    private const val PREFS_NAME = "senior_tasks_prefs"
    private const val KEY_TASKS_JSON = "tasks_json"
    private const val KEY_NEXT_ID = "next_task_id"

    fun loadTasks(context: Context): List<SeniorTask> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_TASKS_JSON, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        SeniorTask(
                            id = obj.getInt("id"),
                            title = obj.getString("title"),
                            done = obj.optBoolean("done", false)
                        )
                    )
                }
            }.sortedBy { it.done }
        }.getOrDefault(emptyList())
    }

    fun addTask(context: Context, title: String): List<SeniorTask> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nextId = prefs.getInt(KEY_NEXT_ID, 1)
        prefs.edit().putInt(KEY_NEXT_ID, nextId + 1).apply()

        val task = SeniorTask(
            id = nextId,
            title = title.trim(),
            done = false
        )
        val updated = (loadTasks(context) + task).sortedBy { it.done }
        saveTasks(context, updated)
        return updated
    }

    fun updateTask(context: Context, taskId: Int, title: String, done: Boolean): List<SeniorTask> {
        val updated = loadTasks(context).map { task ->
            if (task.id == taskId) {
                task.copy(title = title.trim(), done = done)
            } else {
                task
            }
        }.sortedBy { it.done }
        saveTasks(context, updated)
        return updated
    }

    fun deleteTask(context: Context, taskId: Int): List<SeniorTask> {
        val updated = loadTasks(context).filterNot { it.id == taskId }
        saveTasks(context, updated)
        return updated
    }

    private fun saveTasks(context: Context, tasks: List<SeniorTask>) {
        val array = JSONArray()
        tasks.forEach { task ->
            array.put(
                JSONObject().apply {
                    put("id", task.id)
                    put("title", task.title)
                    put("done", task.done)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TASKS_JSON, array.toString())
            .apply()
    }
}
