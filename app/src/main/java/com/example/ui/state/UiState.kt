package com.example.ui.state

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object AppRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_EARN = "earn"
    const val ROUTE_TASKS = "tasks"
    const val ROUTE_WALLET = "wallet"
    const val ROUTE_PROFILE = "profile"
    const val ROUTE_REFERRAL = "referral"
    const val ROUTE_NOTIFICATIONS = "notifications"
    const val ROUTE_ADMIN = "admin"
}
