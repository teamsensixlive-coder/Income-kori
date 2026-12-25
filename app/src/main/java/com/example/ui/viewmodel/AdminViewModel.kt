package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.firebase.AdminRepository
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.Announcement
import com.example.data.model.AppBranding
import com.example.data.model.AppConfig
import com.example.data.model.CatalogTask
import com.example.data.model.RewardClaim
import com.example.data.model.SurveyItem
import com.example.data.model.TaskSubmission
import com.example.data.model.UserProfile
import com.example.data.model.WalletSummary
import com.example.data.model.WithdrawalRequest
import com.example.ui.state.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val repository: AdminRepository,
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<ActionFeedback?>(null)
    val feedback: StateFlow<ActionFeedback?> = _feedback.asStateFlow()

    val usersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeAllUsers().asUiState("admin_users")

    val walletsState: StateFlow<UiState<List<WalletSummary>>> =
        repository.observeAllWallets().asUiState("admin_wallets")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeAllWithdrawals().asUiState("admin_withdrawals")

    val submissionsState: StateFlow<UiState<List<TaskSubmission>>> =
        repository.observeAllTaskSubmissions().asUiState("admin_submissions")

    val claimsState: StateFlow<UiState<List<RewardClaim>>> =
        repository.observeAllRewardClaims().asUiState("admin_claims")

    val tasksState: StateFlow<UiState<List<CatalogTask>>> =
        repository.observeAllCatalogTasks().asUiState("admin_tasks")

    val surveysState: StateFlow<UiState<List<SurveyItem>>> =
        repository.observeAllSurveys().asUiState("admin_surveys")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repository.observeAllAnnouncements().asUiState("admin_announcements")

    val appConfigState: StateFlow<UiState<AppConfig>> =
        repository.observeAppConfig().asUiState("admin_config")

    val brandingState: StateFlow<UiState<AppBranding>> =
        repository.observePublicBranding().asUiState("admin_branding")

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = error.unwrapFirestoreError()
                if (root !is FirebaseFirestoreException && error is CancellationException) {
                    throw error
                }
                if (BuildConfig.DEBUG) Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Unable to load $label."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun clearFeedback() {
        _feedback.value = null
    }

    fun reviewWithdrawal(request: WithdrawalRequest, status: String, note: String) {
        runAction("Withdrawal marked as $status.") {
            repository.reviewWithdrawal(request, status, note)
        }
    }

    fun reviewTaskSubmission(submission: TaskSubmission, approve: Boolean, note: String) {
        runAction(if (approve) "Task approved & reward credited." else "Task proof rejected.") {
            repository.reviewTaskSubmission(submission, approve, note)
        }
    }

    fun reviewRewardClaim(claim: RewardClaim, approve: Boolean) {
        runAction(if (approve) "Reward claim approved & credited." else "Reward claim rejected.") {
            repository.reviewRewardClaim(claim, approve)
        }
    }

    fun updateUserStatus(userId: String, verificationStatus: String, accountStatus: String) {
        runAction("User status updated ($verificationStatus / $accountStatus).") {
            repository.updateUserStatus(userId, verificationStatus, accountStatus)
        }
    }

    fun adjustUserWallet(userId: String, deltaAmount: Double, reason: String) {
        runAction("Wallet adjusted successfully.") {
            repository.adjustUserWallet(userId, deltaAmount, reason)
        }
    }

    fun saveCatalogTask(task: CatalogTask) {
        runAction("Task saved to live catalog.") {
            repository.saveCatalogTask(task)
        }
    }

    fun toggleTaskActive(taskId: String, active: Boolean) {
        runAction(if (active) "Task activated." else "Task paused.") {
            repository.toggleCatalogTaskActive(taskId, active)
        }
    }

    fun deleteCatalogTask(taskId: String) {
        runAction("Task deleted.") {
            repository.deleteCatalogTask(taskId)
        }
    }

    fun saveSurvey(survey: SurveyItem) {
        runAction("Survey published.") {
            repository.saveSurvey(survey)
        }
    }

    fun toggleSurveyActive(surveyId: String, active: Boolean) {
        runAction(if (active) "Survey activated." else "Survey paused.") {
            repository.toggleSurveyActive(surveyId, active)
        }
    }

    fun deleteSurvey(surveyId: String) {
        runAction("Survey deleted.") {
            repository.deleteSurvey(surveyId)
        }
    }

    fun saveAnnouncement(announcement: Announcement) {
        runAction("Announcement published.") {
            repository.saveAnnouncement(announcement)
        }
    }

    fun toggleAnnouncementActive(id: String, active: Boolean) {
        runAction(if (active) "Announcement shown." else "Announcement hidden.") {
            repository.toggleAnnouncementActive(id, active)
        }
    }

    fun deleteAnnouncement(id: String) {
        runAction("Announcement deleted.") {
            repository.deleteAnnouncement(id)
        }
    }

    fun saveAppConfig(config: AppConfig) {
        runAction("App configuration saved.") {
            repository.saveAppConfig(config)
        }
    }

    fun savePublicBranding(branding: AppBranding, onSaved: ((AppBranding) -> Unit)? = null) {
        runAction("Branding & banners published.") {
            val res = repository.savePublicBranding(branding)
            if (res.isSuccess) onSaved?.invoke(branding)
            res
        }
    }

    fun sendUserNotification(userId: String, title: String, body: String, type: String = "ANNOUNCEMENT") {
        runAction("Notification sent to user inbox.") {
            repository.sendDirectNotification(userId, title, body, type)
        }
    }

    fun approveAllPendingClaims(claims: List<RewardClaim>) {
        val pending = claims.filter { it.status == "PENDING" }
        if (pending.isEmpty()) return
        runAction("Approved ${pending.size} pending claim(s).") {
            var lastError: Throwable? = null
            for (claim in pending) {
                val res = repository.reviewRewardClaim(claim, approve = true)
                if (res.isFailure) {
                    lastError = res.exceptionOrNull()
                }
            }
            if (lastError != null) Result.failure(lastError) else Result.success(Unit)
        }
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.fold(
                onSuccess = { _feedback.value = ActionFeedback(successMessage, false) },
                onFailure = { err ->
                    _feedback.value = ActionFeedback(err.message ?: "Admin action failed.", true)
                }
            )
        }
    }

    private companion object {
        const val TAG = "AdminVM"
    }
}
