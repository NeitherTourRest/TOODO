package com.example.toodo.data.repository

import com.example.toodo.data.local.db.dao.*
import com.example.toodo.data.local.db.entity.*
import com.example.toodo.data.mapper.toDomain
import com.example.toodo.data.mapper.toEntity
import com.example.toodo.domain.model.*
import com.example.toodo.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val taskDao: TaskDao,
    private val subTaskDao: SubTaskDao,
    private val taskListDao: TaskListDao,
    private val recurrenceRuleDao: RecurrenceRuleDao,
    private val reminderConfigDao: ReminderConfigDao,
    private val completionRecordDao: CompletionRecordDao
) : TaskRepository {

    override fun getTodayTasks(todayEpochDay: Long): Flow<List<Task>> {
        val todayDate = LocalDate.ofEpochDay(todayEpochDay)
        val todayStartMillis = todayDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val todayEndMillis = todayDate.plusDays(1)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
        val todayDayOfWeek = todayDate.dayOfWeek

        return combine(
            taskDao.getOneTimeTodayTasks(todayEndMillis),
            taskDao.getDailyTasks(),
            taskDao.getRecurringTasks(),
            completionRecordDao.getByDate(todayEpochDay),
            taskDao.getCompletedTodayTasks(todayStartMillis, todayEndMillis, todayEpochDay)
        ) { oneTimeEntities, dailyEntities, recurringEntities, todayCompletions, completedTodayEntities ->
            // Skip records also hide a task for today, but only records with a
            // real completion timestamp should appear in the completed section.
            val hiddenTaskIds = todayCompletions.map { it.taskId }.toSet()
            val completedTaskIds = todayCompletions
                .filter { it.completedAt > 0 }
                .map { it.taskId }
                .toSet()
            val completionTimes = todayCompletions
                .filter { it.completedAt > 0 }
                .associate { it.taskId to it.completedAt }

            // Filter daily: exclude those already completed or skipped today
            val filteredDaily = dailyEntities.filter { it.id !in hiddenTaskIds }

            // Filter recurring: exclude completed/skipped today AND match day-of-week
            val filteredRecurring = recurringEntities.filter { entity ->
                if (entity.id in hiddenTaskIds) return@filter false
                matchesToday(entity, todayDayOfWeek)
            }

            val completedEntities = completedTodayEntities.filter { it.id in completedTaskIds }

            // Merge: uncompleted today + completed today
            val allEntities = oneTimeEntities + filteredDaily + filteredRecurring + completedEntities
            allEntities.map { entity ->
                val task = mapEntityToTask(entity)
                // Daily/recurring templates keep a completedAt from their last
                // occurrence. Only treat them as completed when there is a
                // record for today, otherwise they would stay struck through
                // forever after the first completion.
                if (entity.taskType != "ONE_TIME") {
                    val completedAt = completionTimes[entity.id]
                    task.copy(
                        completedAt = completedAt?.let { java.time.Instant.ofEpochMilli(it) }
                    )
                } else {
                    task
                }
            }
        }
    }

    override fun getFocusTasks(): Flow<List<Task>> {
        return taskDao.getFocusTasks().map { entities ->
            entities.map { mapEntityToTask(it) }
        }
    }

    override fun searchTasks(query: String): Flow<List<Task>> {
        return taskDao.searchTasks(query).map { entities ->
            entities.map { mapEntityToTask(it) }
        }
    }

    override fun getTasksByList(listId: Long): Flow<List<Task>> {
        return taskDao.getTasksByList(listId).map { entities ->
            entities.map { mapEntityToTask(it) }
        }
    }

    override fun getTasksByDateRange(startMillis: Long, endMillis: Long): Flow<List<Task>> {
        return taskDao.getTasksByDateRange(startMillis, endMillis).map { entities ->
            entities.map { mapEntityToTask(it) }
        }
    }

    override fun getTaskById(id: Long): Flow<Task?> {
        return taskDao.observeById(id).map { entity ->
            entity?.let { mapEntityToTask(it) }
        }
    }

    override suspend fun createTask(
        task: Task,
        recurrenceRule: RecurrenceRule?,
        reminders: List<ReminderConfig>,
        subTasks: List<SubTask>
    ): Long {
        // Save recurrence rule first if present
        val ruleId = recurrenceRule?.let { recurrenceRuleDao.insert(it.toEntity()) }

        // Save the task
        val entity = task.toEntity().copy(recurrenceRuleId = ruleId ?: task.recurrenceRuleId)
        val taskId = taskDao.insert(entity)

        // Save reminders with correct taskId
        if (reminders.isNotEmpty()) {
            reminderConfigDao.insertAll(
                reminders.map { it.toEntity().copy(taskId = taskId) }
            )
        }

        // Save sub-tasks with correct parentId
        subTasks.forEach { subTask ->
            subTaskDao.insert(subTask.toEntity().copy(parentId = taskId))
        }

        return taskId
    }

    override suspend fun updateTask(task: Task) {
        taskDao.update(task.toEntity())
    }

    override suspend fun updateTaskDetails(
        task: Task,
        recurrenceRule: RecurrenceRule?,
        reminders: List<ReminderConfig>,
        subTasks: List<SubTask>
    ) {
        val existing = taskDao.getById(task.id)
        var ruleId = existing?.recurrenceRuleId

        if (recurrenceRule != null) {
            if (ruleId != null) {
                recurrenceRuleDao.update(recurrenceRule.toEntity().copy(id = ruleId))
            } else {
                ruleId = recurrenceRuleDao.insert(recurrenceRule.toEntity())
            }
        } else if (ruleId != null) {
            recurrenceRuleDao.deleteById(ruleId)
            ruleId = null
        }

        taskDao.update(task.toEntity().copy(recurrenceRuleId = ruleId))

        reminderConfigDao.deleteByTaskId(task.id)
        reminders.forEach { reminder ->
            reminderConfigDao.insert(reminder.toEntity().copy(taskId = task.id))
        }

        subTaskDao.deleteByParentId(task.id)
        subTasks.forEachIndexed { index, subTask ->
            subTaskDao.insert(
                subTask.toEntity().copy(
                    id = 0,
                    parentId = task.id,
                    sortOrder = index
                )
            )
        }
    }

    override suspend fun deleteTask(taskId: Long) {
        taskDao.deleteById(taskId)
    }

    override suspend fun completeTask(taskId: Long, date: Long, isFocus: Boolean) {
        val now = java.time.Instant.now().toEpochMilli()
        taskDao.updateCompletedAt(taskId, now)
        completionRecordDao.insert(
            CompletionRecordEntity(
                taskId = taskId,
                date = date,
                completedAt = now,
                isFocusTask = isFocus
            )
        )
    }

    override suspend fun uncompleteTask(taskId: Long, date: Long) {
        taskDao.updateCompletedAt(taskId, null)
        val record = completionRecordDao.getByTaskAndDate(taskId, date)
        record?.let { completionRecordDao.delete(it) }
    }

    override suspend fun skipTodayTask(taskId: Long, date: Long) {
        // A zero timestamp marks a "hidden today" record rather than a real
        // completion. It keeps the task out of today's list without showing a
        // strikethrough entry in the completed section.
        completionRecordDao.insert(
            CompletionRecordEntity(
                taskId = taskId,
                date = date,
                completedAt = 0L,
                isFocusTask = false
            )
        )
    }

    override suspend fun updateFocusStatus(taskId: Long, isFocus: Boolean) {
        taskDao.updateFocusStatus(taskId, isFocus)
    }

    override suspend fun updateDueDate(taskId: Long, dueDate: Long?) {
        taskDao.updateDueDate(taskId, dueDate)
    }

    override suspend fun addSubTask(subTask: SubTask): Long {
        return subTaskDao.insert(subTask.toEntity())
    }

    override suspend fun updateSubTask(subTask: SubTask) {
        subTaskDao.update(subTask.toEntity())
    }

    override suspend fun deleteSubTask(subTaskId: Long) {
        val dummy = SubTaskEntity(id = subTaskId, parentId = 0, title = "")
        subTaskDao.delete(dummy)
    }

    override suspend fun addReminderConfig(config: ReminderConfig): Long {
        return reminderConfigDao.insert(config.toEntity())
    }

    override suspend fun deleteRemindersForTask(taskId: Long) {
        reminderConfigDao.deleteByTaskId(taskId)
    }

    override fun getRemindersForTask(taskId: Long): Flow<List<ReminderConfig>> {
        return reminderConfigDao.getByTaskId(taskId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    // ─── Private helpers ────────────────────────────────────────────────────

    /** Check if a recurring task matches today's day-of-week based on its recurrence rule. */
    private fun matchesToday(entity: TaskEntity, todayDayOfWeek: java.time.DayOfWeek): Boolean {
        if (entity.taskType != "RECURRING") return true
        val ruleId = entity.recurrenceRuleId ?: return true // no rule = always shows
        val rule = runBlocking { recurrenceRuleDao.getById(ruleId) } ?: return true
        val ruleDomain = rule.toDomain()
        // If rule specifies days, today must match; otherwise show always
        return ruleDomain.byDay.isEmpty() || ruleDomain.byDay.contains(todayDayOfWeek)
    }

    /** Load all related entities and map a TaskEntity to domain Task. */
    private fun mapEntityToTask(entity: TaskEntity): Task {
        val list = entity.listId?.let { runBlocking { taskListDao.getById(it) } }
        val rule = entity.recurrenceRuleId?.let { runBlocking { recurrenceRuleDao.getById(it) } }
        val reminders = runBlocking { reminderConfigDao.getByTaskIdOnce(entity.id) }
        val subTasks = runBlocking { subTaskDao.getByParentIdOnce(entity.id) }
        val task = entity.toDomain(list, rule, reminders, subTasks)
        // Recurring templates are completed per occurrence, not permanently.
        // Today's query re-applies today's completion timestamp for the
        // completed section; other screens should always see them as active.
        return if (entity.taskType == "ONE_TIME") task else task.copy(completedAt = null)
    }
}
