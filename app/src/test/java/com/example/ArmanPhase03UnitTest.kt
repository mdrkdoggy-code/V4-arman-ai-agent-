package com.example

import com.example.core.localization.stringsFor
import com.example.core.util.JalaliDate
import com.example.core.util.JalaliDateUtil
import com.example.data.local.entity.PlannedTaskEntity
import com.example.data.local.entity.ProductionStageRecordEntity
import com.example.data.local.entity.ProjectEntity
import com.example.data.local.entity.TeamMemberEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ProductionStageStatus
import com.example.data.model.RecurrenceType
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.TaskWithDetails
import com.example.data.repository.TaskMessageFormatter
import com.example.data.repository.TaskStatusMath
import com.example.service.backup.LocalBackupService
import com.example.service.notification.ReminderScheduleMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArmanPhase03UnitTest {

    @Test
    fun jalaliTimeParsingFormattingAndCalendarMathWorkAccurately() {
        assertEquals(540, JalaliDateUtil.parseTimeMinutes("09:00"))
        assertEquals(870, JalaliDateUtil.parseTimeMinutes("۱۴:۳۰"))
        assertNull(JalaliDateUtil.parseTimeMinutes("25:00"))
        assertNull(JalaliDateUtil.parseTimeMinutes("12:99"))
        assertNull(JalaliDateUtil.parseTimeMinutes(""))

        assertEquals("09:05", JalaliDateUtil.formatTimeMinutes(545, usePersianDigits = false))
        assertEquals("۰۹:۰۵", JalaliDateUtil.formatTimeMinutes(545, usePersianDigits = true))

        val d1 = JalaliDate(1405, 1, 10)
        val d2 = JalaliDate(1405, 1, 15)
        assertEquals(5, JalaliDateUtil.daysBetween(d1, d2))
        assertEquals(-5, JalaliDateUtil.daysBetween(d2, d1))

        // Monthly recurrence clamps 31st day cleanly on 30-day & 29-day months
        val shahrivar31 = JalaliDate(1405, 6, 31)
        assertEquals(JalaliDate(1405, 7, 30), JalaliDateUtil.addOneJalaliMonth(shahrivar31))
        val bahman30 = JalaliDate(1404, 11, 30)
        assertEquals(JalaliDate(1404, 12, 29), JalaliDateUtil.addOneJalaliMonth(bahman30))
    }

    @Test
    fun taskStatusMathHandlesNormalizationStageMappingAndOverdueLogic() {
        assertEquals(TaskStatus.NOT_STARTED, TaskStatusMath.normalize(TaskStatus.TODO))
        assertEquals(TaskStatus.PLANNED, TaskStatusMath.normalize(TaskStatus.BLOCKED))
        assertEquals(TaskStatus.WAITING_FOR_REVIEW, TaskStatusMath.mapStageStatusToTaskStatus(ProductionStageStatus.REJECTED))
        assertEquals(ProductionStageStatus.COMPLETED, TaskStatusMath.mapTaskStatusToStageStatus(TaskStatus.COMPLETED))

        val now = JalaliDateUtil.parseJalaliToEpochMillis("1405/05/10")!!
        val (pastOverdue, pastDays) = TaskStatusMath.computeOverdue(
            plannedDateJalali = "1405/05/01",
            deadlineDateJalali = "1405/05/06",
            deadlineTimeMinutes = null,
            status = TaskStatus.IN_PROGRESS,
            nowEpochMillis = now
        )
        assertTrue(pastOverdue)
        assertEquals(4, pastDays)

        val (doneOverdue, doneDays) = TaskStatusMath.computeOverdue(
            plannedDateJalali = "1405/05/01",
            deadlineDateJalali = "1405/05/06",
            deadlineTimeMinutes = null,
            status = TaskStatus.COMPLETED,
            nowEpochMillis = now
        )
        assertFalse(doneOverdue)
        assertEquals(0, doneDays)

        val (cancelledOverdue, _) = TaskStatusMath.computeOverdue(
            plannedDateJalali = "1405/05/01",
            deadlineDateJalali = "1405/05/06",
            deadlineTimeMinutes = null,
            status = TaskStatus.CANCELLED,
            nowEpochMillis = now
        )
        assertFalse(cancelledOverdue)
    }

    @Test
    fun reminderScheduleMathComputesOffsetsSnoozeAndAllRecurrences() {
        val jDate = JalaliDate(1405, 6, 15)
        val epoch = JalaliDateUtil.toEpochMillisWithTime(jDate, 600) // 10:00
        val task = PlannedTaskEntity(
            id = "t1",
            title = "Edit Reel",
            plannedDateEpochMillis = epoch,
            plannedDateJalali = "1405/06/15",
            deadlineDateEpochMillis = epoch,
            deadlineDateJalali = "1405/06/15",
            deadlineTimeMinutes = 600,
            priority = TaskPriority.HIGH,
            status = TaskStatus.PLANNED,
            reminderEnabled = true,
            reminderOffsetMinutes = 45
        )
        val expectedTrigger = epoch - (45 * 60_000L)
        assertEquals(expectedTrigger, ReminderScheduleMath.computeTaskReminderTriggerEpoch(task))
        assertNull(ReminderScheduleMath.computeTaskReminderTriggerEpoch(task.copy(status = TaskStatus.COMPLETED)))
        assertNull(ReminderScheduleMath.computeTaskReminderTriggerEpoch(task.copy(reminderEnabled = false)))

        // Recurrence types
        assertEquals(JalaliDate(1405, 6, 16), ReminderScheduleMath.computeNextRecurrenceDate(jDate, RecurrenceType.DAILY, 0, 1))
        assertEquals(JalaliDate(1405, 6, 22), ReminderScheduleMath.computeNextRecurrenceDate(jDate, RecurrenceType.WEEKLY, 0, 1))
        assertEquals(JalaliDate(1405, 7, 15), ReminderScheduleMath.computeNextRecurrenceDate(jDate, RecurrenceType.MONTHLY, 0, 1))
        assertEquals(JalaliDate(1405, 6, 18), ReminderScheduleMath.computeNextRecurrenceDate(jDate, RecurrenceType.CUSTOM_DAYS, 0, 3))

        // Selected weekdays mask (Saturday = bit 0, Tuesday = bit 3)
        val satDay = JalaliDateUtil.weekDaysAround(1405, 6, 15).first()
        val satMaskTueOnly = 1 shl 3
        val nextTue = ReminderScheduleMath.computeNextRecurrenceDate(satDay, RecurrenceType.SELECTED_WEEKDAYS, satMaskTueOnly, 1)
        assertNotNull(nextTue)
        assertEquals(3, JalaliDateUtil.dayOfWeekSaturdayFirst(nextTue!!.year, nextTue.month, nextTue.day))
    }

    @Test
    fun messageTemplateFormatterSubstitutesAllPlaceholdersInEnAndFa() {
        val epoch = JalaliDateUtil.parseJalaliToEpochMillis("1405/06/20")!!
        val task = PlannedTaskEntity(
            id = "t_msg",
            projectId = "p1",
            assignedMemberId = "m1",
            stageId = "s1",
            title = "Final Color Grading",
            plannedDateEpochMillis = epoch,
            plannedDateJalali = "1405/06/20",
            deadlineDateEpochMillis = epoch,
            deadlineDateJalali = "1405/06/20",
            deadlineTimeMinutes = 930, // 15:30
            status = TaskStatus.IN_PROGRESS
        )
        val detail = TaskWithDetails(
            task = task,
            project = ProjectEntity(
                id = "p1", name = "Studio Alpha", clientName = "Alpha",
                startDateEpochMillis = epoch, startDateJalali = "1405/01/01",
                createdAtEpochMillis = epoch, updatedAtEpochMillis = epoch
            ),
            assignedMember = TeamMemberEntity(
                id = "m1", fullName = "Sara Karimi",
                createdAtEpochMillis = epoch, createdAtJalali = "1405/01/01", updatedAtEpochMillis = epoch
            ),
            stage = ProductionStageRecordEntity(
                id = "s1", contentItemId = "c1", stageName = "Coloring", sequenceOrder = 3
            )
        )

        val enRendered = TaskMessageFormatter.render(
            "Hi {employee}, task {task} ({stage}) for {project} is due {deadlineDate} at {deadlineTime}.",
            detail,
            stringsFor(AppLanguage.EN)
        )
        assertEquals(
            "Hi Sara Karimi, task Final Color Grading (Coloring) for Studio Alpha is due 1405/06/20 at 15:30.",
            enRendered
        )

        val faRendered = TaskMessageFormatter.render(
            "سلام {employee}، کار {task} تا {deadlineDate} ساعت {deadlineTime}",
            detail,
            stringsFor(AppLanguage.FA)
        )
        assertTrue(faRendered.contains("Sara Karimi"))
        assertTrue(faRendered.contains("۱۴۰۵/۰۶/۲۰"))
        assertTrue(faRendered.contains("۱۵:۳۰"))
    }

    @Test
    fun backupServiceExposesSchemaVersion4AndSignature() {
        assertEquals(4, LocalBackupService.CURRENT_SCHEMA_VERSION)
        assertEquals("ARMAN_AGENT_LOCAL_BACKUP", LocalBackupService.APP_SIGNATURE)
    }
}
