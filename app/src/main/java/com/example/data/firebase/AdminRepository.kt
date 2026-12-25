package com.example.data.firebase

import com.example.config.AppDefaults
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Admin-only Firestore repository. Every operation is strictly guarded server-side
 * by `isAdmin()` in `firestore.rules`. Non-admin clients receive PERMISSION_DENIED.
 */
class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun <T> Flow<T>.logAdminError(
        operationType: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val rootError = error.unwrapFirestoreError()
        if (rootError is CancellationException && rootError !is FirebaseFirestoreException) {
            throw rootError
        }
        if (auth.currentUser != null) {
            handleFirestoreError(rootError, operationType, path)
        }
        throw error
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        emitAll(
            db.collection("users").snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAdminError(OperationType.LIST, "users")
        )
    }

    fun observeAllWallets(): Flow<List<WalletSummary>> = flow {
        emitAll(
            db.collection("wallets").snapshots()
                .map { snap -> snap.toObjects(WalletSummary::class.java, estimate) }
                .logAdminError(OperationType.LIST, "wallets")
        )
    }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> = flow {
        emitAll(
            db.collectionGroup("withdrawals").snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAdminError(OperationType.LIST, "collectionGroup/withdrawals")
        )
    }

    fun observeAllTaskSubmissions(): Flow<List<TaskSubmission>> = flow {
        emitAll(
            db.collectionGroup("taskSubmissions").snapshots()
                .map { snap ->
                    snap.toObjects(TaskSubmission::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAdminError(OperationType.LIST, "collectionGroup/taskSubmissions")
        )
    }

    fun observeAllRewardClaims(): Flow<List<RewardClaim>> = flow {
        emitAll(
            db.collectionGroup("rewardClaims").snapshots()
                .map { snap ->
                    snap.toObjects(RewardClaim::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAdminError(OperationType.LIST, "collectionGroup/rewardClaims")
        )
    }

    fun observeAllCatalogTasks(): Flow<List<CatalogTask>> = flow {
        emitAll(
            db.collection("catalogTasks").snapshots()
                .map { snap ->
                    snap.toObjects(CatalogTask::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAdminError(OperationType.LIST, "catalogTasks")
        )
    }

    fun observeAllSurveys(): Flow<List<SurveyItem>> = flow {
        emitAll(
            db.collection("surveys").snapshots()
                .map { snap ->
                    snap.toObjects(SurveyItem::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAdminError(OperationType.LIST, "surveys")
        )
    }

    fun observeAllAnnouncements(): Flow<List<Announcement>> = flow {
        emitAll(
            db.collection("announcements").snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAdminError(OperationType.LIST, "announcements")
        )
    }

    fun observeAppConfig(): Flow<AppConfig> = flow {
        val path = "appConfig/${AppDefaults.GLOBAL_CONFIG_DOC_ID}"
        emitAll(
            db.collection("appConfig").document(AppDefaults.GLOBAL_CONFIG_DOC_ID).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppConfig::class.java, estimate) ?: AppConfig()
                    } else AppConfig()
                }
                .logAdminError(OperationType.GET, path)
        )
    }

    suspend fun reviewWithdrawal(
        request: WithdrawalRequest,
        newStatus: String,
        adminNote: String,
    ): Result<Unit> {
        if (request.userId.isBlank() || request.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid withdrawal reference."))
        }
        if (newStatus !in listOf("APPROVED", "REJECTED", "PAID")) {
            return Result.failure(IllegalArgumentException("Unsupported withdrawal status."))
        }
        val path = "users/${request.userId}/withdrawals/${request.id}"
        return try {
            val wdRef = db.collection("users").document(request.userId)
                .collection("withdrawals").document(request.id)
            val walletRef = db.collection("wallets").document(request.userId)
            val txRef = db.collection("users").document(request.userId)
                .collection("transactions").document("tx_wd_${request.id}")
            val notifRef = db.collection("users").document(request.userId)
                .collection("notifications").document("notif_wd_${request.id}_$newStatus")

            val cleanNote = adminNote.trim().take(300)

            db.runTransaction { tx ->
                val currentWallet = tx.get(walletRef)
                val avail = (currentWallet.getDouble("availableBalance") ?: 0.0)
                val totalWithdrawn = (currentWallet.getDouble("totalWithdrawn") ?: 0.0)
                val wdUpdates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanNote.isNotEmpty()) {
                    wdUpdates["adminNote"] = cleanNote
                }
                tx.update(wdRef, wdUpdates)

                if (newStatus == "PAID" && request.status != "PAID") {
                    val newAvail = (avail - request.amount).coerceAtLeast(0.0)
                    tx.set(
                        walletRef,
                        mapOf(
                            "userId" to request.userId,
                            "availableBalance" to newAvail,
                            "totalWithdrawn" to (totalWithdrawn + request.amount),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                        SetOptions.merge()
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to request.userId,
                            "title" to "${request.method} Payout Paid",
                            "category" to "WITHDRAWAL",
                            "amount" to request.amount,
                            "credit" to false,
                            "status" to "PAID",
                            "referenceId" to request.id,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                val notifBody = when (newStatus) {
                    "PAID" -> "Your ${request.method} payout of ${AppDefaults.formatCurrency(request.amount)} to ${request.paymentNumber} has been marked Paid."
                    "APPROVED" -> "Your ${request.method} payout request of ${AppDefaults.formatCurrency(request.amount)} was approved and queued for payout."
                    else -> "Your ${request.method} payout request was rejected." + if (cleanNote.isNotEmpty()) " Note: $cleanNote" else ""
                }
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to request.userId,
                        "title" to "Withdrawal $newStatus",
                        "body" to notifBody.take(500),
                        "type" to "WITHDRAWAL",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewTaskSubmission(
        submission: TaskSubmission,
        approve: Boolean,
        adminNote: String,
    ): Result<Unit> {
        if (submission.userId.isBlank() || submission.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid submission reference."))
        }
        val path = "users/${submission.userId}/taskSubmissions/${submission.id}"
        val newStatus = if (approve) "APPROVED" else "REJECTED"
        return try {
            val subRef = db.collection("users").document(submission.userId)
                .collection("taskSubmissions").document(submission.id)
            val walletRef = db.collection("wallets").document(submission.userId)
            val txRef = db.collection("users").document(submission.userId)
                .collection("transactions").document("tx_task_${submission.id}")
            val notifRef = db.collection("users").document(submission.userId)
                .collection("notifications").document("notif_task_${submission.id}_$newStatus")
            val cleanNote = adminNote.trim().take(300)

            db.runTransaction { tx ->
                val currentWallet = tx.get(walletRef)
                val taskRef = if (approve && submission.status != "APPROVED" && submission.taskId.isNotBlank()) {
                    db.collection("catalogTasks").document(submission.taskId)
                } else null
                val taskSnap = taskRef?.let { tx.get(it) }
                val subUpdates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanNote.isNotEmpty()) {
                    subUpdates["adminNote"] = cleanNote
                }
                tx.update(subRef, subUpdates)

                if (approve && submission.status != "APPROVED") {
                    if (taskRef != null && taskSnap != null && taskSnap.exists()) {
                        val currentSlots = taskSnap.getLong("completedSlots") ?: 0L
                        tx.update(taskRef, "completedSlots", currentSlots + 1L)
                    }
                    val avail = currentWallet.getDouble("availableBalance") ?: 0.0
                    val totalEarned = currentWallet.getDouble("totalEarned") ?: 0.0
                    val todayEarned = currentWallet.getDouble("todayEarned") ?: 0.0
                    val tasksDone = currentWallet.getLong("completedTasksCount") ?: 0L
                    val pendingBal = currentWallet.getDouble("pendingBalance") ?: 0.0
                    val totalWithdrawn = currentWallet.getDouble("totalWithdrawn") ?: 0.0
                    tx.set(
                        walletRef,
                        mapOf(
                            "userId" to submission.userId,
                            "availableBalance" to (avail + submission.rewardAmount),
                            "pendingBalance" to pendingBal,
                            "totalEarned" to (totalEarned + submission.rewardAmount),
                            "totalWithdrawn" to totalWithdrawn,
                            "todayEarned" to (todayEarned + submission.rewardAmount),
                            "completedTasksCount" to (tasksDone + 1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                        SetOptions.merge()
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to submission.userId,
                            "title" to submission.taskTitle.take(120),
                            "category" to "TASK",
                            "amount" to submission.rewardAmount,
                            "credit" to true,
                            "status" to "APPROVED",
                            "referenceId" to submission.id,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to submission.userId,
                        "title" to if (approve) "Task Approved!" else "Task Rejected",
                        "body" to (
                            if (approve) {
                                "\"${submission.taskTitle}\" approved — ${AppDefaults.formatCurrency(submission.rewardAmount)} credited to your wallet."
                            } else {
                                "\"${submission.taskTitle}\" was rejected." + if (cleanNote.isNotEmpty()) " Reason: $cleanNote" else ""
                            }
                            ).take(500),
                        "type" to "REWARD",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewRewardClaim(claim: RewardClaim, approve: Boolean): Result<Unit> {
        if (claim.userId.isBlank() || claim.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid claim reference."))
        }
        val path = "users/${claim.userId}/rewardClaims/${claim.id}"
        val newStatus = if (approve) "APPROVED" else "REJECTED"
        return try {
            val claimRef = db.collection("users").document(claim.userId)
                .collection("rewardClaims").document(claim.id)
            val walletRef = db.collection("wallets").document(claim.userId)
            val txRef = db.collection("users").document(claim.userId)
                .collection("transactions").document("tx_cl_${claim.id}")
            val notifRef = db.collection("users").document(claim.userId)
                .collection("notifications").document("notif_cl_${claim.id}_$newStatus")

            db.runTransaction { tx ->
                val currentWallet = tx.get(walletRef)
                tx.update(
                    claimRef,
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                if (approve && claim.status != "APPROVED") {
                    val avail = currentWallet.getDouble("availableBalance") ?: 0.0
                    val totalEarned = currentWallet.getDouble("totalEarned") ?: 0.0
                    val todayEarned = currentWallet.getDouble("todayEarned") ?: 0.0
                    val pendingBal = currentWallet.getDouble("pendingBalance") ?: 0.0
                    val totalWithdrawn = currentWallet.getDouble("totalWithdrawn") ?: 0.0
                    val streak = currentWallet.getLong("checkinStreak") ?: 0L
                    val adsToday = currentWallet.getLong("adsWatchedToday") ?: 0L

                    val walletUpdates = mutableMapOf<String, Any>(
                        "userId" to claim.userId,
                        "availableBalance" to (avail + claim.rewardAmount),
                        "pendingBalance" to pendingBal,
                        "totalEarned" to (totalEarned + claim.rewardAmount),
                        "totalWithdrawn" to totalWithdrawn,
                        "todayEarned" to (todayEarned + claim.rewardAmount),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (claim.claimType == "CHECKIN") {
                        walletUpdates["checkinStreak"] = streak + 1L
                    } else if (claim.claimType == "AD_SSV") {
                        walletUpdates["adsWatchedToday"] = adsToday + 1L
                    }
                    tx.set(walletRef, walletUpdates, SetOptions.merge())

                    val txCategory = when (claim.claimType) {
                        "CHECKIN" -> "CHECKIN"
                        "AD_SSV" -> "AD"
                        else -> "SURVEY"
                    }
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to claim.userId,
                            "title" to claim.title.take(120),
                            "category" to txCategory,
                            "amount" to claim.rewardAmount,
                            "credit" to true,
                            "status" to "APPROVED",
                            "referenceId" to claim.id,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to claim.userId,
                        "title" to if (approve) "Reward Credited!" else "Reward Claim Rejected",
                        "body" to (
                            if (approve) {
                                "${claim.title} verified — ${AppDefaults.formatCurrency(claim.rewardAmount)} added to your wallet."
                            } else {
                                "${claim.title} could not be verified and was rejected."
                            }
                            ).take(500),
                        "type" to if (claim.claimType == "CHECKIN") "DAILY_REWARD" else "REWARD",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserStatus(
        userId: String,
        verificationStatus: String,
        accountStatus: String,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            db.collection("users").document(userId).update(
                mapOf(
                    "verificationStatus" to verificationStatus,
                    "accountStatus" to accountStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustUserWallet(
        userId: String,
        deltaAmount: Double,
        reason: String,
    ): Result<Unit> {
        if (deltaAmount == 0.0) {
            return Result.failure(IllegalArgumentException("Adjustment amount must not be zero."))
        }
        val cleanReason = reason.trim().ifBlank {
            if (deltaAmount > 0) "Admin Bonus Credit" else "Admin Balance Adjustment"
        }.take(120)
        val path = "wallets/$userId"
        return try {
            val walletRef = db.collection("wallets").document(userId)
            val txId = "tx_adj_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
            val txRef = db.collection("users").document(userId).collection("transactions").document(txId)
            val notifRef = db.collection("users").document(userId).collection("notifications").document("notif_$txId")

            db.runTransaction { tx ->
                val current = tx.get(walletRef)
                val avail = current.getDouble("availableBalance") ?: 0.0
                val totalEarned = current.getDouble("totalEarned") ?: 0.0
                val pendingBal = current.getDouble("pendingBalance") ?: 0.0
                val totalWithdrawn = current.getDouble("totalWithdrawn") ?: 0.0
                val newAvail = (avail + deltaAmount).coerceAtLeast(0.0)
                val newEarned = if (deltaAmount > 0) totalEarned + deltaAmount else totalEarned

                tx.set(
                    walletRef,
                    mapOf(
                        "userId" to userId,
                        "availableBalance" to newAvail,
                        "pendingBalance" to pendingBal,
                        "totalEarned" to newEarned,
                        "totalWithdrawn" to totalWithdrawn,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge()
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to userId,
                        "title" to cleanReason,
                        "category" to "BONUS",
                        "amount" to kotlin.math.abs(deltaAmount),
                        "credit" to (deltaAmount > 0),
                        "status" to "APPROVED",
                        "referenceId" to txId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to userId,
                        "title" to if (deltaAmount > 0) "Bonus Credited" else "Wallet Adjusted",
                        "body" to "$cleanReason (${if (deltaAmount > 0) "+" else "-"}${AppDefaults.formatCurrency(kotlin.math.abs(deltaAmount))})",
                        "type" to "REWARD",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCatalogTask(task: CatalogTask): Result<Unit> {
        val docId = task.id.ifBlank { "task_${System.currentTimeMillis()}" }
        val path = "catalogTasks/$docId"
        return try {
            db.collection("catalogTasks").document(docId).set(
                mapOf(
                    "title" to task.title.trim().take(120),
                    "description" to task.description.trim().take(400),
                    "category" to task.category.trim().take(40),
                    "requirements" to task.requirements.trim().take(300),
                    "steps" to task.steps.trim().take(1000),
                    "rewardAmount" to task.rewardAmount.coerceIn(1.0, 2000.0),
                    "estimatedMinutes" to task.estimatedMinutes.coerceIn(1L, 120L),
                    "maxSlots" to task.maxSlots.coerceIn(0L, 100_000L),
                    "completedSlots" to task.completedSlots.coerceAtLeast(0L),
                    "actionUrl" to task.actionUrl.trim().take(500),
                    "active" to task.active,
                    "requiresManualReview" to task.requiresManualReview,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCatalogTaskActive(taskId: String, active: Boolean): Result<Unit> {
        val path = "catalogTasks/$taskId"
        return try {
            db.collection("catalogTasks").document(taskId).update("active", active).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCatalogTask(taskId: String): Result<Unit> {
        val path = "catalogTasks/$taskId"
        return try {
            db.collection("catalogTasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSurvey(survey: SurveyItem): Result<Unit> {
        val docId = survey.id.ifBlank { "survey_${System.currentTimeMillis()}" }
        val path = "surveys/$docId"
        return try {
            db.collection("surveys").document(docId).set(
                mapOf(
                    "title" to survey.title.trim().take(120),
                    "provider" to survey.provider.trim().take(60),
                    "rewardAmount" to survey.rewardAmount.coerceIn(1.0, 500.0),
                    "estimatedMinutes" to survey.estimatedMinutes.coerceIn(1L, 60L),
                    "questionsCount" to survey.questionsCount.coerceIn(1L, 100L),
                    "active" to survey.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSurveyActive(surveyId: String, active: Boolean): Result<Unit> {
        val path = "surveys/$surveyId"
        return try {
            db.collection("surveys").document(surveyId).update("active", active).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSurvey(surveyId: String): Result<Unit> {
        val path = "surveys/$surveyId"
        return try {
            db.collection("surveys").document(surveyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAnnouncement(announcement: Announcement): Result<Unit> {
        val docId = announcement.id.ifBlank { "ann_${System.currentTimeMillis()}" }
        val path = "announcements/$docId"
        return try {
            db.collection("announcements").document(docId).set(
                mapOf(
                    "title" to announcement.title.trim().take(120),
                    "message" to announcement.message.trim().take(500),
                    "priority" to if (announcement.priority == "IMPORTANT") "IMPORTANT" else "NORMAL",
                    "active" to announcement.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAnnouncementActive(id: String, active: Boolean): Result<Unit> {
        val path = "announcements/$id"
        return try {
            db.collection("announcements").document(id).update("active", active).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> {
        val path = "announcements/$id"
        return try {
            db.collection("announcements").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
        val path = "appConfig/${AppDefaults.GLOBAL_CONFIG_DOC_ID}"
        return try {
            db.collection("appConfig").document(AppDefaults.GLOBAL_CONFIG_DOC_ID).set(
                mapOf(
                    "maintenanceMode" to config.maintenanceMode,
                    "maintenanceMessage" to config.maintenanceMessage.trim().take(300),
                    "minWithdrawalAmount" to config.minWithdrawalAmount.coerceIn(10.0, 50000.0),
                    "dailyEarningGoal" to config.dailyEarningGoal.coerceIn(10.0, 10000.0),
                    "dailyAdLimit" to config.dailyAdLimit.coerceIn(1L, 100L),
                    "adRewardAmount" to config.adRewardAmount.coerceIn(0.5, 500.0),
                    "referralBonusAmount" to config.referralBonusAmount.coerceIn(0.0, 1000.0),
                    "updateBannerEnabled" to config.updateBannerEnabled,
                    "latestVersionCode" to config.latestVersionCode.coerceIn(1L, 10_000L),
                    "latestVersionName" to config.latestVersionName.trim().ifBlank { "1.0" }.take(24),
                    "updateMessage" to config.updateMessage.trim().take(300),
                    "updateUrl" to config.updateUrl.trim().take(500),
                    "forceUpdate" to config.forceUpdate,
                    "supportTelegramUrl" to config.supportTelegramUrl.trim().take(300),
                    "supportWhatsappUrl" to config.supportWhatsappUrl.trim().take(300),
                    "supportEmail" to config.supportEmail.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDirectNotification(
        userId: String,
        title: String,
        body: String,
        type: String = "ANNOUNCEMENT",
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        val cleanBody = body.trim().take(500)
        if (userId.isBlank() || cleanTitle.isEmpty() || cleanBody.isEmpty()) {
            return Result.failure(IllegalArgumentException("Title and message are required."))
        }
        val safeType = if (type in listOf("NEW_TASK", "REWARD", "WITHDRAWAL", "REFERRAL", "DAILY_REWARD", "ANNOUNCEMENT")) {
            type
        } else "ANNOUNCEMENT"
        val notifId = "notif_admin_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "users/$userId/notifications/$notifId"
        return try {
            db.collection("users").document(userId)
                .collection("notifications").document(notifId)
                .set(
                    mapOf(
                        "userId" to userId,
                        "title" to cleanTitle,
                        "body" to cleanBody,
                        "type" to safeType,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observePublicBranding(): Flow<AppBranding> = observePublicBrandingFlow(db)

    suspend fun savePublicBranding(branding: AppBranding): Result<Unit> {
        val path = "publicBranding/${AppDefaults.PUBLIC_BRANDING_DOC_ID}"
        return try {
            db.collection("publicBranding").document(AppDefaults.PUBLIC_BRANDING_DOC_ID).set(
                mapOf(
                    "appTitle" to branding.appTitle.trim().ifBlank { "Income Kori" }.take(40),
                    "loginTitle" to branding.loginTitle.trim().ifBlank { "Welcome back!" }.take(60),
                    "loginSubtitle" to branding.loginSubtitle.trim().take(140),
                    "registerTitle" to branding.registerTitle.trim().ifBlank { "Create Account" }.take(60),
                    "registerSubtitle" to branding.registerSubtitle.trim().take(140),
                    "logoImage" to branding.logoImage.trim().take(240_000),
                    "showLogoImage" to branding.showLogoImage,
                    "loginBannerImage" to branding.loginBannerImage.trim().take(240_000),
                    "loginShowBanner" to branding.loginShowBanner,
                    "loginBannerOpacity" to branding.loginBannerOpacity.coerceIn(0.05, 1.0),
                    "registerBannerImage" to branding.registerBannerImage.trim().take(240_000),
                    "registerShowBanner" to branding.registerShowBanner,
                    "homeHeroBanner" to branding.homeHeroBanner.trim().take(240_000),
                    "referralHeroBanner" to branding.referralHeroBanner.trim().take(240_000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}

fun observePublicBrandingFlow(db: FirebaseFirestore): Flow<AppBranding> = flow {
    val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
    emitAll(
        db.collection("publicBranding").document(AppDefaults.PUBLIC_BRANDING_DOC_ID)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(AppBranding::class.java, estimate) ?: AppBranding()
                } else AppBranding()
            }
            .catch { e ->
                val root = e.unwrapFirestoreError()
                if (root is CancellationException && root !is FirebaseFirestoreException) throw root
                emit(AppBranding())
            }
    )
}

