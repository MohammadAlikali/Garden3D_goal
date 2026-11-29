# Life Garden — Progress Calculation Rules

All goal progress percentages, growth stages, habit consistency metrics, and period statistics are computed deterministically by `com.example.core.ProgressEngine` from persisted Room Database records.

## 1. Core Guarantees
- **No random progress:** Progress never changes randomly or merely because the app was opened.
- **No silent auto-completion:** Unfinished tasks remain unfinished until explicitly marked completed by the user.
- **Single source of truth:** The 3D OpenGL ES garden and 2D fallback canvas visualize `GoalProgressResult` computed by `ProgressEngine`; the renderer never computes or mutates progress.

## 2. Task-Based & Weighted Progress
- **Planned tasks:** All tasks linked to a goal or period.
- **Cancelled tasks:** Tasks with `status == TaskStatus.CANCELLED` are **excluded** from eligible work and never count as completed.
- **Eligible tasks:** All tasks with `status != TaskStatus.CANCELLED`.
- **Formula:**
  $$\text{Progress \%} = \frac{\sum_{t \in \text{Completed}} \max(0.01, w_t)}{\sum_{t \in \text{Eligible}} \max(0.01, w_t)} \times 100$$

## 3. Milestone-Based Progress
- Milestones support custom weights (`MilestoneEntity.weight`).
- When a milestone has linked tasks (`task.milestoneId == milestone.id`), its fraction is `1.0` if `milestone.isCompleted`, otherwise the weighted completion ratio of its linked eligible tasks.
- If a goal has both milestones and unlinked direct tasks, milestones contribute 50% (weighted) and unlinked tasks contribute 50% (weighted). If only milestones exist, milestones contribute 100%.

## 4. Parent-Child Goal Hierarchies (No Double Counting)
- Parent goals traverse their descendant subtree using a visited-goal set and a `linkedMapOf<Long, TaskEntity>` keyed by `task.id`.
- Every underlying leaf task is counted **at most once**, preventing duplicate progress inflation across multi-level hierarchies (`Vision → Yearly → Monthly → Weekly → Daily`).
- If a parent goal has child goals and zero leaf tasks in its subtree, it averages its non-archived child goals' progress percentages.

## 5. Manual Progress Goals
- When `GoalEntity.isManualProgress == true`, the goal uses `manualProgressPercent` directly and displays a **"Manual Estimate"** badge in the UI.

## 6. Overdue Tasks
- A task is overdue **only** when `task.dateEpochDay < todayEpochDay` AND `task.status` is `NOT_STARTED` or `IN_PROGRESS`.
- Future tasks (`dateEpochDay > todayEpochDay`), `COMPLETED`, `SKIPPED`, and `CANCELLED` tasks are never counted as overdue.

## 7. Botanical Growth Stage Mapping
| Progress Range | Growth Stage |
|---|---|
| `0%` | Seed |
| `1% – 14%` | Sprout |
| `15% – 34%` | Young Plant |
| `35% – 54%` | Sapling |
| `55% – 79%` | Developing Tree |
| `80% – 99%` | Mature Tree |
| `100%` or `isCompleted` | Flowering Tree |
