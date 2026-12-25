package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.config.AdMobConfig
import com.example.config.AppDefaults
import com.example.data.firebase.IncomeKoriRepository
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.CatalogTask
import com.example.data.model.ReferralRecord
import com.example.data.model.RewardClaim
import com.example.data.model.SurveyItem
import com.example.data.model.TaskSubmission
import com.example.data.model.TransactionRecord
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

data class ActionFeedback(
    val message: String,
    val isError: Boolean = false,
)

class IncomeKoriViewModel(
    private val repository: IncomeKoriRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<ActionFeedback?>(null)
    val feedback: StateFlow<ActionFeedback?> = _feedback.asStateFlow()

    private val _selectedTaskCategory = MutableStateFlow("All")
    val selectedTaskCategory: StateFlow<String> = _selectedTaskCategory.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).asUiState("profile")

    val walletState: StateFlow<UiState<WalletSummary>> =
        repository.observeWallet(currentUserId).asUiState("wallet")

    val transactionsState: StateFlow<UiState<List<TransactionRecord>>> =
        repository.observeTransactions(currentUserId).asUiState("transactions")

    val rewardClaimsState: StateFlow<UiState<List<RewardClaim>>> =
        repository.observeRewardClaims(currentUserId).asUiState("rewardClaims")

    val taskSubmissionsState: StateFlow<UiState<List<TaskSubmission>>> =
        repository.observeTaskSubmissions(currentUserId).asUiState("taskSubmissions")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeWithdrawals(currentUserId).asUiState("withdrawals")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).asUiState("notifications")

    val referralsState: StateFlow<UiState<List<ReferralRecord>>> =
        repository.observeReferrals(currentUserId).asUiState("referrals")

    val catalogTasksState: StateFlow<UiState<List<CatalogTask>>> =
        repository.observeCatalogTasks(currentUserId)
            .map { remote -> if (remote.isEmpty()) AppDefaults.starterTasks else remote }
            .asUiState("catalogTasks")

    val surveysState: StateFlow<UiState<List<SurveyItem>>> =
        repository.observeSurveys(currentUserId)
            .map { remote -> if (remote.isEmpty()) AppDefaults.starterSurveys else remote }
            .asUiState("surveys")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repository.observeAnnouncements(currentUserId)
            .map { remote -> if (remote.isEmpty()) AppDefaults.starterAnnouncements else remote }
            .asUiState("announcements")

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = error.unwrapFirestoreError()
                if (root !is FirebaseFirestoreException && error is CancellationException) {
                    throw error
                }
                if (BuildConfig.DEBUG) Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Unable to load $label right now."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun selectTaskCategory(category: String) {
        _selectedTaskCategory.value = category
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun postFeedback(message: String, isError: Boolean = false) {
        _feedback.value = ActionFeedback(message = message, isError = isError)
    }

    fun claimDailyCheckin(dayNumber: Int, rewardAmount: Double) {
        runAction(
            successMessage = "Day $dayNumber check-in submitted for server verification (${AppDefaults.formatCurrency(rewardAmount)})."
        ) {
            repository.submitDailyCheckin(dayNumber, rewardAmount)
        }
    }

    fun submitAdReward(currentAdsToday: Int, dailyLimit: Int = AdMobConfig.DEFAULT_DAILY_AD_LIMIT) {
        runAction(
            successMessage = "Ad session logged. Reward credits after server-side AdMob SSV verification."
        ) {
            repository.submitAdRewardSession(currentAdsToday, dailyLimit)
        }
    }

    fun submitSurvey(survey: SurveyItem, summary: String) {
        runAction(
            successMessage = "Survey submitted! Reward (${AppDefaults.formatCurrency(survey.rewardAmount)}) is pending verification."
        ) {
            repository.submitSurveyClaim(survey, summary)
        }
    }

    fun submitTaskProof(task: CatalogTask, proofNote: String, proofUrl: String) {
        runAction(
            successMessage = "Proof submitted for \"${task.title}\". Status: Pending review."
        ) {
            repository.submitTaskProof(task, proofNote, proofUrl)
        }
    }

    fun submitWithdrawal(
        method: String,
        paymentNumber: String,
        amount: Double,
        availableBalance: Double,
        note: String,
    ) {
        runAction(
            successMessage = "$method withdrawal request for ${AppDefaults.formatCurrency(amount)} submitted (Pending)."
        ) {
            repository.submitWithdrawalRequest(method, paymentNumber, amount, availableBalance, note)
        }
    }

    fun updateProfile(fullName: String, phone: String) {
        runAction(successMessage = "Profile updated successfully.") {
            repository.updateProfile(fullName, phone)
        }
    }

    fun applyReferralCode(code: String, ownCode: String) {
        runAction(successMessage = "Referral code applied. Bonus unlocks once eligibility is verified.") {
            repository.applyReferralCode(code, ownCode)
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }

    private fun runAction(
        successMessage: String,
        block: suspend () -> Result<Unit>,
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    _feedback.value = ActionFeedback(message = successMessage, isError = false)
                },
                onFailure = { error ->
                    _feedback.value = ActionFeedback(
                        message = error.message ?: "Request could not be completed.",
                        isError = true
                    )
                }
            )
        }
    }

    private companion object {
        const val TAG = "IncomeKoriVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
