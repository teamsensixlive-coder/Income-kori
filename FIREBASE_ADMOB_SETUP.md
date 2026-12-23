# Income Kori — Firebase, Cloud Functions, FCM & AdMob Setup Guide

## Already Configured Automatically
- **Firebase Project:** `gen-lang-client-0481225553`
- **Firestore Database (Enterprise Edition):** `ai-studio-android-incomeko-112d1fc0-73f0-4870-a9b6-65d5629ba48e`
- **Authentication:** Google Sign-In via Jetpack Credential Manager (`app/google-services.json` includes debug SHA-1)
- **Zero-Trust Security Rules:** `/firestore.rules` (verified against `/firestore.test.js`)

## Manual Setup for Production Services

### 1. Google AdMob Rewarded Ads + Server-Side Verification (SSV)
1. Update `app/src/main/java/com/example/config/AdMobConfig.kt`:
   - Set `USE_TEST_ADS = false`
   - Paste your live `PRODUCTION_REWARDED_AD_UNIT_ID`
   - Paste your deployed Cloud Function URL in `SSV_ENDPOINT_PLACEHOLDER`
2. Add the official Google Mobile Ads dependency (`com.google.android.gms:play-services-ads`) to `app/build.gradle.kts` and add your `<meta-data android:name="com.google.android.gms.ads.APPLICATION_ID" .../>` in `AndroidManifest.xml`.
3. Configure the **SSV callback URL** in your AdMob console to verify ad completion signatures server-side before crediting `/wallets/{uid}` and writing to `/users/{uid}/transactions`.

### 2. Firebase Cloud Functions (Server-Side Ledger & Anti-Fraud)
Deploy Cloud Functions using the Firebase Admin SDK to handle privileged operations that clients are blocked from performing by `firestore.rules`:
- **`verifyAdMobReward` (HTTPS):** Validates Google AdMob SSV ECDSA signature, enforces daily ad limit, atomically updates `/wallets/{uid}` and writes `APPROVED` ledger entry.
- **`onRewardClaimCreated` (Firestore trigger):** Checks `checkin_YYYY-MM-DD` / `survey_<id>` claims, prevents duplicates/abuse, increments streak & `/wallets/{uid}`.
- **`onTaskSubmissionUpdated` (Admin action):** Credits `/wallets/{uid}` when admin changes status from `PENDING` to `APPROVED`.
- **`onWithdrawalUpdated` (Admin action):** Deducts `availableBalance`, updates `totalWithdrawn`, logs payout entry when marked `PAID`.
- **`onReferralQualified`:** Verifies friend completed first approved task (and is not a duplicate device/self-referral) before awarding referral bonus.

### 3. Firebase Cloud Messaging (FCM)
1. Add `com.google.firebase:firebase-messaging` in `app/build.gradle.kts`.
2. Add a `FirebaseMessagingService` subclass and declare `POST_NOTIFICATIONS` runtime permission flow for Android 13+.
3. Send push messages from Cloud Functions when tasks, withdrawals, referrals, or announcements update.

### 4. Optional Email/Password Authentication
Google Sign-In is enabled automatically. If you want Email/Password + password reset + email verification in production, enable **Email/Password** inside **Firebase Console -> Authentication -> Sign-in method**.

### 5. Companion Admin Panel Compatibility
Add admin UID documents inside `/admins/{adminUid}` (via Firebase Console/Admin SDK). Admins can manage:
- `/catalogTasks`, `/surveys`, `/announcements`, `/appConfig`
- `/users/{uid}/taskSubmissions`, `/users/{uid}/withdrawals`, `/users/{uid}/rewardClaims`
- `/wallets/{uid}`, `/users/{uid}/transactions`, `/users/{uid}/referrals`
