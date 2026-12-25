package io.github.aprilfi.tickdone.data.sync

import io.github.aprilfi.tickdone.data.model.CompletionEvent
import io.github.aprilfi.tickdone.data.model.RewardState
import io.github.aprilfi.tickdone.data.model.SubTask
import io.github.aprilfi.tickdone.data.model.Tag
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskList
import io.github.aprilfi.tickdone.data.model.TaskReminder
import io.github.aprilfi.tickdone.data.model.TaskTagCrossRef
import io.github.aprilfi.tickdone.data.model.Countdown
import org.json.JSONArray
import org.json.JSONObject

data class SyncSnapshot(
    val syncedAt: Long,
    val lists: List<TaskList>,
    val tasks: List<Task>,
    val tags: List<Tag>,
    val taskTags: List<TaskTagCrossRef>,
    val subtasks: List<SubTask>,
    val reminders: List<TaskReminder>,
    val reward: RewardState?,
    val events: List<CompletionEvent>,
    val countdowns: List<Countdown> = emptyList()
)

object SyncJson {

    fun export(snapshot: SyncSnapshot): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("syncedAt", snapshot.syncedAt)

        root.put("lists", JSONArray().apply {
            snapshot.lists.forEach {
                put(JSONObject()
                    .put("id", it.id).put("name", it.name).put("isInbox", it.isInbox)
                    .put("sortOrder", it.sortOrder).put("createdAt", it.createdAt))
            }
        })
        root.put("tasks", JSONArray().apply {
            snapshot.tasks.forEach {
                put(JSONObject()
                    .put("id", it.id).put("listId", it.listId).put("title", it.title)
                    .put("notes", it.notes).put("priority", it.priority)
                    .put("quadrant", it.quadrant)
                    .put("dueAt", it.dueAt ?: JSONObject.NULL).put("hasTime", it.hasTime)
                    .put("completed", it.completed).put("completedAt", it.completedAt ?: JSONObject.NULL)
                    .put("createdAt", it.createdAt).put("updatedAt", it.updatedAt)
                    .put("sortOrder", it.sortOrder)
                    .put("repeatRule", it.repeatRule ?: JSONObject.NULL)
                    .put("repeatFromCompletion", it.repeatFromCompletion)
                    .put("repeatParentId", it.repeatParentId)
                    .put("repeatBase", it.repeatBase ?: JSONObject.NULL)
                    .put("continuousReminder", it.continuousReminder))
            }
        })
        root.put("tags", JSONArray().apply {
            snapshot.tags.forEach {
                put(JSONObject().put("id", it.id).put("name", it.name).put("colorArgb", it.colorArgb))
            }
        })
        root.put("taskTags", JSONArray().apply {
            snapshot.taskTags.forEach {
                put(JSONObject().put("taskId", it.taskId).put("tagId", it.tagId))
            }
        })
        root.put("subtasks", JSONArray().apply {
            snapshot.subtasks.forEach {
                put(JSONObject()
                    .put("id", it.id).put("taskId", it.taskId).put("title", it.title)
                    .put("completed", it.completed).put("sortOrder", it.sortOrder))
            }
        })
        root.put("reminders", JSONArray().apply {
            snapshot.reminders.forEach {
                put(JSONObject()
                    .put("id", it.id).put("taskId", it.taskId).put("offsetMinutes", it.offsetMinutes))
            }
        })
        snapshot.reward?.let {
            root.put("rewardState", JSONObject()
                .put("totalPoints", it.totalPoints).put("currentStreak", it.currentStreak)
                .put("longestStreak", it.longestStreak)
                .put("lastCompletedDate", it.lastCompletedDate ?: JSONObject.NULL)
                .put("dailyGoal", it.dailyGoal).put("notifyMilestones", it.notifyMilestones))
        }
        root.put("completionEvents", JSONArray().apply {
            snapshot.events.forEach {
                put(JSONObject()
                    .put("date", it.date).put("count", it.count)
                    .put("points", it.points).put("isMakeup", it.isMakeup))
            }
        })
        root.put("countdowns", JSONArray().apply {
            snapshot.countdowns.forEach {
                put(JSONObject()
                    .put("id", it.id).put("name", it.name).put("type", it.type)
                    .put("isLunar", it.isLunar).put("year", it.year ?: JSONObject.NULL)
                    .put("month", it.month).put("day", it.day).put("isLeapMonth", it.isLeapMonth)
                    .put("reminderEnabled", it.reminderEnabled)
                    .put("advanceMinutes", it.advanceMinutes).put("repeatYearly", it.repeatYearly)
                    .put("createdAt", it.createdAt))
            }
        })
        return root.toString(2)
    }

    fun parse(text: String): SyncSnapshot {
        val root = JSONObject(text)
        val syncedAt = root.optLong("syncedAt", System.currentTimeMillis())
        fun arr(key: String): JSONArray = root.optJSONArray(key) ?: JSONArray()
        fun optLong(obj: JSONObject, key: String): Long? =
            if (obj.isNull(key)) null else obj.optLong(key)

        val lists = mutableListOf<TaskList>()
        for (i in 0 until arr("lists").length()) {
            val o = arr("lists").getJSONObject(i)
            lists += TaskList(
                id = o.optLong("id"), name = o.optString("name"), isInbox = o.optBoolean("isInbox"),
                sortOrder = o.optInt("sortOrder"), createdAt = o.optLong("createdAt")
            )
        }
        val tasks = mutableListOf<Task>()
        for (i in 0 until arr("tasks").length()) {
            val o = arr("tasks").getJSONObject(i)
            tasks += Task(
                id = o.optLong("id"), listId = o.optLong("listId"), title = o.optString("title"),
                notes = o.optString("notes"), priority = o.optInt("priority"),
                quadrant = o.optInt("quadrant", -1),
                dueAt = optLong(o, "dueAt"), hasTime = o.optBoolean("hasTime"),
                completed = o.optBoolean("completed"), completedAt = optLong(o, "completedAt"),
                createdAt = o.optLong("createdAt"), updatedAt = o.optLong("updatedAt"),
                sortOrder = o.optInt("sortOrder"),
                repeatRule = if (o.isNull("repeatRule")) null else o.optString("repeatRule"),
                repeatFromCompletion = o.optBoolean("repeatFromCompletion"),
                repeatParentId = o.optLong("repeatParentId"),
                repeatBase = optLong(o, "repeatBase"),
                continuousReminder = o.optBoolean("continuousReminder")
            )
        }
        val tags = mutableListOf<Tag>()
        for (i in 0 until arr("tags").length()) {
            val o = arr("tags").getJSONObject(i)
            tags += Tag(id = o.optLong("id"), name = o.optString("name"), colorArgb = o.optLong("colorArgb"))
        }
        val links = mutableListOf<TaskTagCrossRef>()
        for (i in 0 until arr("taskTags").length()) {
            val o = arr("taskTags").getJSONObject(i)
            links += TaskTagCrossRef(taskId = o.optLong("taskId"), tagId = o.optLong("tagId"))
        }
        val subtasks = mutableListOf<SubTask>()
        for (i in 0 until arr("subtasks").length()) {
            val o = arr("subtasks").getJSONObject(i)
            subtasks += SubTask(
                id = o.optLong("id"), taskId = o.optLong("taskId"), title = o.optString("title"),
                completed = o.optBoolean("completed"), sortOrder = o.optInt("sortOrder")
            )
        }
        val reminders = mutableListOf<TaskReminder>()
        for (i in 0 until arr("reminders").length()) {
            val o = arr("reminders").getJSONObject(i)
            reminders += TaskReminder(
                id = o.optLong("id"), taskId = o.optLong("taskId"), offsetMinutes = o.optInt("offsetMinutes")
            )
        }
        val reward = root.optJSONObject("rewardState")?.let {
            RewardState(
                totalPoints = it.optInt("totalPoints"),
                currentStreak = it.optInt("currentStreak"),
                longestStreak = it.optInt("longestStreak"),
                lastCompletedDate = if (it.isNull("lastCompletedDate")) null else it.optString("lastCompletedDate"),
                dailyGoal = it.optInt("dailyGoal", 5),
                notifyMilestones = it.optBoolean("notifyMilestones", true)
            )
        }
        val events = mutableListOf<CompletionEvent>()
        for (i in 0 until arr("completionEvents").length()) {
            val o = arr("completionEvents").getJSONObject(i)
            events += CompletionEvent(
                date = o.optString("date"), count = o.optInt("count"),
                points = o.optInt("points"), isMakeup = o.optBoolean("isMakeup")
            )
        }
        val countdowns = mutableListOf<Countdown>()
        for (i in 0 until arr("countdowns").length()) {
            val o = arr("countdowns").getJSONObject(i)
            countdowns += Countdown(
                id = o.optLong("id"),
                name = o.optString("name"),
                type = o.optInt("type"),
                isLunar = o.optBoolean("isLunar"),
                year = optLong(o, "year")?.toInt(),
                month = o.optInt("month"),
                day = o.optInt("day"),
                isLeapMonth = o.optBoolean("isLeapMonth"),
                reminderEnabled = o.optBoolean("reminderEnabled"),
                advanceMinutes = o.optInt("advanceMinutes"),
                repeatYearly = o.optBoolean("repeatYearly"),
                createdAt = o.optLong("createdAt")
            )
        }
        return SyncSnapshot(syncedAt, lists, tasks, tags, links, subtasks, reminders, reward, events, countdowns)
    }
}
