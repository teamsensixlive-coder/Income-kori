package com.example.data.firebase

import com.example.config.AdMobConfig
import com.example.config.AppDefaults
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class IncomeKoriRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun generateReferralCode(uid: String): String {
        val cleaned = uid.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }
        val suffix = (cleaned + "KORI26").take(6)
        return "IK$suffix"
    }

    private fun <T> Flow<T>.logOnFirestoreError(
        uid: String,
        operationType: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val rootError = error.unwrapFirestoreError()
        if (rootError is CancellationException && rootError !is FirebaseFirestoreException) {
            throw rootError
        }
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(rootError, operationType, path)
        }
        throw error
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, estimate)
                    } else null
                }
                .logOnFirestoreError(userId, OperationType.GET, path)
        )
    }

    fun observeWallet(userId: String): Flow<WalletSummary> = flow {
        val path = "wallets/$userId"
        emitAll(
            db.collection("wallets").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(WalletSummary::class.java, estimate)
                            ?: WalletSummary(userId = userId)
                    } else {
                        WalletSummary(userId = userId)
                    }
                }
                .logOnFirestoreError(userId, OperationType.GET, path)
        )
    }

    fun observeTransactions(userId: String): Flow<List<TransactionRecord>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TransactionRecord::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logOnFirestoreError(userId, OperationType.LIST, path)
        )
    }

    fun observeRewardClaims(userId: String): Flow<List<RewardClaim>> = flow {
        val path = "users/$userId/rewardClaims"
        emitAll(
            db.collection("users").document(userId).collection("rewardClaims")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RewardClaim::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logOnFirestoreError(userId, OperationType.LIST, path)
        )
    }

    fun observeTaskSubmissions(userId: String): Flow<List<TaskSubmission>> = flow {
        val path = "users/$userId/taskSubmissions"
        emitAll(
            db.collection("users").document(userId).collection("taskSubmissions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TaskSubmission::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logOnFirestoreError(userId, OperationType.LIST, path)
        )
    }

    fun observeWithdrawals(userId: String): Flow<List<WithdrawalRequest>> = flow {
        val path = "users/$userId/withdrawals"
        emitAll(
            db.collection("users").document(userId).collection("withdrawals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WithdrawalRequest::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logOnFirestoreError(userId, OperationType.LIST, path)
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppNotification::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logOnFirestoreError(userId, OperationType.LIST, path)
        )
    }

    fun observeReferrals(userId: String): Flow<List<ReferralRecord>> = flow {
        val path = "users/$userId/referrals"
        emitAll(
            db.collection("users").document(userId).collection("referrals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ReferralRecord::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logOnFirestoreError(userId, OperationType.LIST, path)
        )
    }

    fun observeCatalogTasks(userId: String): Flow<List<CatalogTask>> = flow {
        val path = "catalogTasks"
        emitAll(
            db.collection("catalogTasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CatalogTask::class.java, estimate)
                        .filter { it.active }
                }
                .logOnFirestoreError(userId, OperationType.LIST, path)
        )
    }

    fun observeSurveys(userId: String): Flow<List<SurveyItem>> = flow {
        val path = "surveys"
        emitAll(
            db.collection("surveys")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SurveyItem::class.java, estimate)
                        .filter { it.active }
                }
                .logOnFirestoreError(userId, OperationType.LIST, path)
        )
    }

    fun observeAnnouncements(userId: String): Flow<List<Announcement>> = flow {
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Announcement::class.java, estimate)
                        .filter { it.active }
                }
                .logOnFirestoreError(userId, OperationType.LIST, path)
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = (user.displayName?.trim().takeUnless { it.isNullOrBlank() } ?: "Income Kori Member")
                    .take(80)
                val safeEmail = (user.email?.trim().takeUnless { it.isNullOrBlank() } ?: "member@incomekori.app")
                    .take(120)
                val safePhoto = user.photoUrl?.toString()?.takeIf {
                    it.startsWith("https://") || it.startsWith("http://")
                }?.take(500)

                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "fullName" to safeName,
                    "email" to safeEmail,
                    "referralCode" to generateReferralCode(uid),
                    "verificationStatus" to "UNVERIFIED",
                    "accountStatus" to "ACTIVE",
                    "role" to "USER",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (!safePhoto.isNullOrBlank()) {
                    payload["photoUrl"] = safePhoto
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Safely writes initial onboarding fields allowed by firestore.rules (/users/{uid}).
     * Never writes unpermitted keys such as PIN hashes or payment preferences.
     */
    suspend fun syncOnboardingProfile(
        fullName: String,
        phone: String,
        referredByCode: String,
    ): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val path = "users/$uid"
        val cleanName = fullName.trim().ifBlank {
            user.displayName?.trim().takeUnless { it.isNullOrBlank() } ?: "Income Kori Member"
        }.take(80)
        val cleanPhone = phone.trim().takeIf { AppDefaults.BD_PHONE_REGEX.matches(it) }.orEmpty()
        val cleanRef = referredByCode.trim().uppercase()
            .takeIf { AppDefaults.REFERRAL_CODE_REGEX.matches(it) }
        val ownCode = generateReferralCode(uid)

        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeEmail = (user.email?.trim().takeUnless { it.isNullOrBlank() } ?: "member@incomekori.app")
                    .take(120)
                val safePhoto = user.photoUrl?.toString()?.takeIf {
                    it.startsWith("https://") || it.startsWith("http://")
                }?.take(500)

                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "email" to safeEmail,
                    "phone" to cleanPhone,
                    "referralCode" to ownCode,
                    "verificationStatus" to "UNVERIFIED",
                    "accountStatus" to "ACTIVE",
                    "role" to "USER",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (!safePhoto.isNullOrBlank()) {
                    payload["photoUrl"] = safePhoto
                }
                if (cleanRef != null && cleanRef != ownCode) {
                    payload["referredByCode"] = cleanRef
                }
                docRef.set(payload).await()
            } else {
                val updateMap = mapOf(
                    "fullName" to cleanName,
                    "phone" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updateMap).await()
                val alreadyReferred = existing.getString("referredByCode").orEmpty()
                if (alreadyReferred.isBlank() && cleanRef != null && cleanRef != ownCode) {
                    try {
                        docRef.update(
                            mapOf(
                                "referredByCode" to cleanRef,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                    } catch (_: Exception) {
                        // Referral update rule rejects invalid or duplicate codes cleanly
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(fullName: String, phone: String): Result<Unit> {
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim()
        if (cleanName.length !in 2..80) {
            return Result.failure(IllegalArgumentException("Full name must be between 2 and 80 characters."))
        }
        if (cleanPhone.isNotEmpty() && !AppDefaults.BD_PHONE_REGEX.matches(cleanPhone)) {
            return Result.failure(IllegalArgumentException("Enter a valid 11-digit mobile number (e.g. 017XXXXXXXX)."))
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            val updates = mapOf(
                "fullName" to cleanName,
                "phone" to cleanPhone,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(rawCode: String, ownCode: String): Result<Unit> {
        val normalized = rawCode.trim().uppercase()
        if (!AppDefaults.REFERRAL_CODE_REGEX.matches(normalized)) {
            return Result.failure(IllegalArgumentException("Referral code must be 6-20 letters or numbers."))
        }
        if (normalized == ownCode.uppercase()) {
            return Result.failure(IllegalArgumentException("Self-referrals are not permitted."))
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "referredByCode" to normalized,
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

    suspend fun submitDailyCheckin(dayNumber: Int, rewardAmount: Double): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val todayKey = AppDefaults.todayDateKey()
        val claimId = "checkin_$todayKey"
        val path = "users/$uid/rewardClaims/$claimId"
        return try {
            val docRef = db.collection("users").document(uid)
                .collection("rewardClaims").document(claimId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("Today's check-in has already been submitted."))
            }
            val payload = mapOf(
                "userId" to uid,
                "claimType" to "CHECKIN",
                "sourceId" to "daily_checkin_day_$dayNumber",
                "title" to "Day $dayNumber Daily Check-in",
                "claimDateKey" to todayKey,
                "rewardAmount" to rewardAmount.coerceIn(1.0, 500.0),
                "status" to "PENDING",
                "verificationToken" to "chk-${UUID.randomUUID().toString().take(12)}",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAdRewardSession(
        currentAdsToday: Int,
        dailyLimit: Int = AdMobConfig.DEFAULT_DAILY_AD_LIMIT,
        rewardAmount: Double = AdMobConfig.DEFAULT_AD_REWARD_AMOUNT,
    ): Result<Unit> {
        if (currentAdsToday >= dailyLimit) {
            return Result.failure(IllegalStateException("Daily rewarded ad limit reached. Please come back tomorrow."))
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val todayKey = AppDefaults.todayDateKey()
        val nonce = UUID.randomUUID().toString().replace("-", "").take(12)
        val claimId = "ad_${todayKey}_$nonce"
        val path = "users/$uid/rewardClaims/$claimId"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "claimType" to "AD_SSV",
                "sourceId" to AdMobConfig.activeRewardedAdUnitId.take(80).replace('/', '_'),
                "title" to "Rewarded Video Ad Verification",
                "claimDateKey" to todayKey,
                "rewardAmount" to rewardAmount.coerceIn(0.5, 500.0),
                "status" to "PENDING",
                "verificationToken" to "ssv_$nonce",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users").document(uid)
                .collection("rewardClaims").document(claimId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSurveyClaim(survey: SurveyItem, responseSummary: String): Result<Unit> {
        if (responseSummary.trim().length < 5) {
            return Result.failure(IllegalArgumentException("Please complete the survey response before submitting."))
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val safeId = survey.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
        val claimId = "survey_$safeId"
        val path = "users/$uid/rewardClaims/$claimId"
        return try {
            val docRef = db.collection("users").document(uid)
                .collection("rewardClaims").document(claimId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("This survey has already been submitted."))
            }
            val payload = mapOf(
                "userId" to uid,
                "claimType" to "SURVEY",
                "sourceId" to safeId,
                "title" to survey.title.take(120),
                "claimDateKey" to AppDefaults.todayDateKey(),
                "rewardAmount" to survey.rewardAmount.coerceIn(1.0, 500.0),
                "status" to "PENDING",
                "verificationToken" to "srv_${UUID.randomUUID().toString().take(12)}",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitTaskProof(
        task: CatalogTask,
        proofNote: String,
        proofUrl: String,
    ): Result<Unit> {
        val cleanNote = proofNote.trim()
        val cleanUrl = proofUrl.trim()
        if (cleanNote.length !in 5..500) {
            return Result.failure(IllegalArgumentException("Proof details must be between 5 and 500 characters."))
        }
        val isDataImage = cleanUrl.startsWith("data:image/jpeg;base64,") ||
            cleanUrl.startsWith("data:image/jpg;base64,") ||
            cleanUrl.startsWith("data:image/png;base64,") ||
            cleanUrl.startsWith("data:image/webp;base64,")
        val isHttpUrl = cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")
        if (cleanUrl.isNotEmpty() && !(isDataImage || isHttpUrl)) {
            return Result.failure(IllegalArgumentException("Please upload a screenshot or enter a valid https:// link."))
        }
        if (cleanUrl.length > 240_000 || (isHttpUrl && cleanUrl.length > 500)) {
            return Result.failure(IllegalArgumentException("Screenshot is too large. Please choose a smaller image."))
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val safeTaskId = task.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
        val submissionId = "sub_${safeTaskId}_${UUID.randomUUID().toString().take(8)}"
        val path = "users/$uid/taskSubmissions/$submissionId"
        return try {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "taskId" to safeTaskId,
                "taskTitle" to task.title.take(120),
                "category" to task.category.take(40),
                "rewardAmount" to task.rewardAmount.coerceIn(1.0, 2000.0),
                "proofNote" to cleanNote,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanUrl.isNotEmpty()) {
                payload["proofUrl"] = cleanUrl
            }
            db.collection("users").document(uid)
                .collection("taskSubmissions").document(submissionId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawalRequest(
        method: String,
        paymentNumber: String,
        amount: Double,
        availableBalance: Double,
        note: String,
    ): Result<Unit> {
        val cleanNumber = paymentNumber.trim()
        val cleanNote = note.trim()
        if (method !in listOf("bKash", "Nagad", "Rocket")) {
            return Result.failure(IllegalArgumentException("Please select bKash, Nagad, or Rocket."))
        }
        if (!AppDefaults.BD_PHONE_REGEX.matches(cleanNumber)) {
            return Result.failure(IllegalArgumentException("Enter a valid 11-digit BD mobile number (e.g. 017XXXXXXXX)."))
        }
        if (amount < AppDefaults.MIN_WITHDRAWAL_AMOUNT || amount > AppDefaults.MAX_WITHDRAWAL_AMOUNT) {
            return Result.failure(
                IllegalArgumentException(
                    "Withdrawal must be between ${AppDefaults.formatCurrency(AppDefaults.MIN_WITHDRAWAL_AMOUNT)} and ${AppDefaults.formatCurrency(AppDefaults.MAX_WITHDRAWAL_AMOUNT)}."
                )
            )
        }
        if (amount > availableBalance) {
            return Result.failure(
                IllegalArgumentException(
                    "Insufficient verified balance (${AppDefaults.formatCurrency(availableBalance)} available)."
                )
            )
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val withdrawalId = "wd_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "users/$uid/withdrawals/$withdrawalId"
        return try {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "method" to method,
                "paymentNumber" to cleanNumber,
                "amount" to amount,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanNote.isNotEmpty()) {
                payload["note"] = cleanNote.take(200)
            }
            db.collection("users").document(uid)
                .collection("withdrawals").document(withdrawalId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/notifications/$notifId"
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(notifId)
                .update(
                    mapOf(
                        "read" to true,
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
