package com.example.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
  @Serializable data object Onboarding : AppRoute
  @Serializable data object Home : AppRoute
  @Serializable data object Garden : AppRoute
  @Serializable data object Planner : AppRoute
  @Serializable data object Goals : AppRoute
  @Serializable data class GoalDetail(val goalId: Long) : AppRoute
  @Serializable data object Calendar : AppRoute
  @Serializable data object Habits : AppRoute
  @Serializable data object Journal : AppRoute
  @Serializable data object Focus : AppRoute
  @Serializable data object Statistics : AppRoute
  @Serializable data object Quotes : AppRoute
  @Serializable data object Settings : AppRoute
}
