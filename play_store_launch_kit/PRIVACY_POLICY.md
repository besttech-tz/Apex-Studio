# Privacy Policy — Apex Coach

**Last Updated:** December 2026  
**Developer Contact:** `bestfurniture110@gmail.com`

Apex Coach ("the App") is designed as an **offline-first, privacy-first personal fitness coaching application**. We believe your body metrics, workout history, nutrition logs, and transformation photos belong strictly to you.

---

## 1. Information Stored Locally on Your Device
When you use Apex Coach, all personal fitness records are saved **exclusively on your Android device** inside private app storage (Android Jetpack DataStore, Room database, and app-private `filesDir`):

- Profile calibration inputs (optional first name, biological sex selection, age tier, height, weight, experience level, training schedule, and equipment preference)
- Workout history, logged weights/reps, personal records (PRs), muscle recovery estimates, and weekly streak counts
- Daily nutrition totals, custom saved Go-To Meals, hydration logs, and weekly check-in entries
- Optional Before/After progress photos that you explicitly choose via the zero-permission Android Photo Picker
- Reminder times, alarm sound choices, and selected offline voice coach persona

**We do not require account registration, and we do not operate servers that collect, profile, or sell your personal health data.**

---

## 2. Permissions & Why They Are Requested
Apex Coach requests only the minimum Android permissions needed for its core workout alarm and coaching features:

- **`POST_NOTIFICATIONS`**: Displays scheduled workout alarms, active workout timer controls, and reminder notifications.
- **`SCHEDULE_EXACT_ALARM` & `USE_FULL_SCREEN_INTENT`**: Fires scheduled workout alarms on time and displays the full-screen wake-up coaching screen when your phone is locked.
- **`FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_MEDIA_PLAYBACK`**: Keeps workout alarm audio and voice coaching playing reliably until you dismiss or start training.
- **`VIBRATE` & `WAKE_LOCK` & `RECEIVE_BOOT_COMPLETED`**: Provides tactile timer/alarm haptics and restores your scheduled alarms automatically after a phone reboot.
- **`INTERNET` & `ACCESS_NETWORK_STATE`**: Used strictly to stream optional exercise demonstration clips (cached locally up to 50 MB) and process optional Google Play Billing purchases or Play Store reviews.

**Zero Broad Storage Permissions:** Apex Coach does **not** request `READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `CAMERA`, `RECORD_AUDIO`, or `ACCESS_FINE_LOCATION`.

---

## 3. Optional In-App Purchases & Subscriptions
Apex Coach offers optional **Apex Coach Pro** upgrades (Monthly subscription, Annual subscription with a 7-day free trial, and Founder Lifetime one-time purchase).

- All billing, trials, renewals, cancellations, and purchase restorations are handled directly by **Google Play Billing**.
- Apex Coach never collects, processes, or stores your credit card or payment credentials.
- Subscriptions can be managed or canceled at any time in **Google Play → Payments & subscriptions**.

---

## 4. Data Export, Backup, and Permanent Deletion
You remain in 100% control of your data at all times:

- **Export / Restore:** Use **Settings → Data & Storage → Export Backup (JSON)** to save a portable backup file anywhere you choose, or import it back on a new device.
- **Clear Media Cache:** Use **Settings → Data & Storage → Clear Exercise Preview Cache** to free cached demonstration clips immediately.
- **Delete All Data:** Use **Settings → Data & Storage → Reset All Progress Data** (or uninstall Apex Coach) to permanently delete all locally stored profile data, workout logs, and progress photos.

---

## 5. Children's Privacy
Apex Coach is intended for general fitness audiences aged 13 and older and does not knowingly collect personal information from children under 13.

---

## 6. Changes to This Policy
If we add optional cloud sync or change how data is handled in future versions, we will update this Privacy Policy and reflect the changes inside the App before any new data practice takes effect.

---

## 7. Contact
Questions about privacy or data handling? Email: `bestfurniture110@gmail.com`
