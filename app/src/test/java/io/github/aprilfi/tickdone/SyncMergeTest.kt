package io.github.aprilfi.tickdone

import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.sync.mergeTasks
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncMergeTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 25)
    private val lastSyncAt = 1_000L

    private fun task(id: Long, updatedAt: Long, title: String = "t$id") =
        Task(id = id, listId = 1, title = title, updatedAt = updatedAt)

    @Test
    fun bothChangedCreatesConflictCopy() {
        val local = listOf(task(1, updatedAt = 2_000L, title = "本地"))
        val remote = listOf(task(1, updatedAt = 3_000L, title = "远端"))
        val result = mergeTasks(local, remote, lastSyncAt, today)
        assertTrue(result.toUpdate.isEmpty())
        assertEquals(1, result.conflictCopies.size)
        val (originalId, copy) = result.conflictCopies.first()
        assertEquals(1L, originalId)
        assertTrue(copy.title.contains("冲突副本"))
        assertTrue(copy.title.contains("远端"))
    }

    @Test
    fun remoteOnlyChangeApplies() {
        val local = listOf(task(1, updatedAt = 500L))
        val remote = listOf(task(1, updatedAt = 2_000L, title = "远端"))
        val result = mergeTasks(local, remote, lastSyncAt, today)
        assertEquals(listOf(1L), result.toUpdate.map { it.id })
        assertTrue(result.conflictCopies.isEmpty())
    }

    @Test
    fun localOnlyChangeKeepsLocal() {
        val local = listOf(task(1, updatedAt = 2_000L, title = "本地"))
        val remote = listOf(task(1, updatedAt = 500L, title = "远端"))
        val result = mergeTasks(local, remote, lastSyncAt, today)
        assertTrue(result.toUpdate.isEmpty())
        assertTrue(result.toInsert.isEmpty())
        assertTrue(result.conflictCopies.isEmpty())
    }

    @Test
    fun remoteOnlyTaskInserts() {
        val remote = listOf(task(9, updatedAt = 2_000L))
        val result = mergeTasks(emptyList(), remote, lastSyncAt, today)
        assertEquals(listOf(9L), result.toInsert.map { it.id })
    }
}
