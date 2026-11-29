package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.BackupManager
import com.example.core.ProgressEngine
import com.example.database.GoalEntity
import com.example.database.LifeGardenDatabase
import com.example.database.TaskEntity
import com.example.models.GoalSpecies
import com.example.models.TaskStatus
import com.example.repositories.LifeGardenRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LifeGardenDatabaseRobolectricTest {

  private lateinit var db: LifeGardenDatabase
  private lateinit var repo: LifeGardenRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, LifeGardenDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repo = LifeGardenRepository(db)
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `creating goal completing tasks and backup restore preserves progress offline`() = runTest {
    val today = 20100L
    val goalId = repo.createGoal(
      GoalEntity(
        title = "Plant Oak",
        species = GoalSpecies.OAK,
        startDateEpochDay = today,
      ),
      initialMilestones = listOf("First Step" to 50f, "Second Step" to 50f),
    )

    val taskId = repo.upsertTask(
      TaskEntity(
        title = "Water sapling",
        dateEpochDay = today,
        goalId = goalId,
        weight = 1f,
      ),
    )

    val insertedTask = db.taskDao().getTaskById(taskId)!!
    repo.setTaskStatus(insertedTask, TaskStatus.COMPLETED)

    val goals = repo.goalsFlow.first()
    val milestones = repo.milestonesFlow.first()
    val tasks = repo.tasksFlow.first()
    val prog = ProgressEngine.computeGoalProgress(goals.first(), goals, milestones, tasks, today)
    // 100% tasks (0.5 weight) + 0% milestones (0.5 weight) = 50%
    assertEquals(50f, prog.progressPercent, 0.01f)

    // Backup & Restore round trip
    val json = BackupManager.exportJson(db)
    val parsed = BackupManager.validateJson(json).getOrThrow()
    assertEquals(1, parsed.goals.size)
    assertEquals(1, parsed.tasks.size)

    db.goalDao().deleteAllGoals()
    assertTrue(repo.goalsFlow.first().isEmpty())

    BackupManager.restoreFromPayload(db, parsed)
    val restoredGoals = repo.goalsFlow.first()
    assertEquals(1, restoredGoals.size)
    assertEquals("Plant Oak", restoredGoals.first().title)
  }
}
