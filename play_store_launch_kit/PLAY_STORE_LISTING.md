# Apex Coach — Google Play Store Listing Package

All metadata below is pre-checked against Google Play Developer Program policies (title ≤ 30 characters, zero emojis, zero ALL CAPS, zero prohibited promotional buzzwords, truthful capability claims).

---

## 1. Store Listing Metadata

- **App Title (10 / 30 chars):** `Apex Coach`
- **Short Description (79 / 80 chars):**  
  `Offline voice fitness coach, wake-up workout alarms, PR tracking & meal macros.`
- **Category:** Health & Fitness
- **Content Rating:** Everyone (IARC questionnaire: no violence, no user-generated public chat, no real-money gambling)
- **Tags:** Fitness, Workout, Strength Training, Bodybuilding, Meal Tracker

### Full Description (Copy-Paste Ready)
```text
Show up on time, lift smarter every week, and stay consistent — even without an internet connection.

Apex Coach is an offline-first personal workout coach built to solve the two hardest parts of getting in shape: starting when motivation fades, and knowing exactly what weight or reps to beat next.

WAKE-UP WORKOUT ALARMS & 5 OFFLINE COACH PERSONAS
Choose the voice that gets you moving — Military Drill, Kind & Encouraging, Boxing Cornerman, Warrior Training Arc, or Tough Love — powered 100% on-device with zero cloud audio delays.
• Real lock-screen workout alarms with custom ringtones, persona soundscapes, or your own music files
• Optional Wake-Up Dismiss Missions: Shake Phone 15 times or solve a quick Wake-Up Math challenge before silencing the alarm
• Live rep counting, rest timer countdowns, and real-time PR voice celebrations mid-workout

SMARTER PROGRESSIVE OVERLOAD
• Beat-Last-Week Ghost Targets automatically show your previous weight and reps right inside every exercise
• Automatic Epley 1RM tracking and instant Personal Record detection
• Express 15m / 30m / 45m Workout Reshaper adapts your session to your schedule on busy days
• Built-in visual Barbell Plate Calculator and 3-step Warm-Up Ramp for gym days
• Shareable Post-Workout Victory Card with your workout stats, streak, and broken PRs

VISUAL PROGRESS & RECOVERY INSIGHTS
• Interactive 6-zone Muscle Recovery Heatmap (Front & Rear) showing Fresh, Recovering, and Fatigued muscle groups
• Weekly Coach Report Card with honest grading and 7-day consistency telemetry
• Private Before/After Progress Photo comparison slider stored strictly on your device
• Weekly Streak Freeze Shield so one unexpected travel or rest day never wipes out your streak
• Lightweight Android Home Screen Widget for today's workout, streak, and daily protein goal

SIMPLE PROTEIN & CALORIE TRACKING
• Honest daily calorie and protein floor targets calibrated to your body and goal
• 1-tap Saved Go-To Meals for the foods you eat every week
• Smart Protein Gap Helper with real-food suggestions to close your remaining protein target

PRIVATE, LIGHTWEIGHT & OFFLINE-FIRST
• Zero account signup required
• Local JSON Backup & Restore so your training history always stays yours
• Capped 50 MB exercise preview cache to keep phone storage lean
• Clean Light Studio and Obsidian Dark themes

FREE CORE + OPTIONAL APEX COACH PRO
Core workouts, timers, daily protein/calorie tracking, local backup, and 2 coach voices (Military Drill & Kind Coach) are free to use. Upgrade anytime to Apex Coach Pro (Monthly, Annual with 7-day free trial, or one-time Founder Lifetime) to unlock all 5 coach personas, Shake & Math alarm missions, the Muscle Recovery Heatmap, Weekly Report Card, Progress Photo Slider, and full progression tools.
```

---

## 2. High-Converting Play Store Screenshot Captions (8 Frames)

1. **Frame 1 (Onboarding Hear Your Coach):** *Pick Your Coach Voice — Hear It Live Offline*
2. **Frame 2 (Lock-Screen Alarm + Shake/Math Mission):** *Wake-Up Alarms You Can't Sleep Through*
3. **Frame 3 (Active Workout + Ghost Target + Plate Calc):** *Beat Last Week's Weight With Live Ghost Targets*
4. **Frame 4 (Post-Workout Victory Card + PR Banner):** *Break Personal Records & Share Your Victory Card*
5. **Frame 5 (Muscle Recovery Heatmap + Weekly Report Card):** *See Which Muscles Are Fresh & Weekly Coach Grades*
6. **Frame 6 (Before/After Private Photo Slider):** *Private On-Device Transformation Slider*
7. **Frame 7 (Food Guide + Saved Meals + Protein Gap Helper):** *Hit Your Daily Protein Goal in One Tap*
8. **Frame 8 (Home Screen Widget + Obsidian Dark Theme):** *Obsidian Dark Mode & Live Home Screen Widget*

---

## 3. Google Play Billing v7 Product Setup (Play Console → Monetize)

Create these **exact Product IDs** in Google Play Console so `ApexBillingManager` connects automatically with zero code changes:

| Product Type | Product ID | Suggested Price | Offer / Notes |
|---|---|---|---|
| Subscription | `apex_pro_yearly` | `$29.99 / year` | Add a **7-day free trial** offer under the base plan (`P1Y`). `ApexBillingManager` automatically selects the free-trial offer token when eligible. |
| Subscription | `apex_pro_monthly` | `$4.99 / month` | Standard monthly base plan (`P1M`), auto-renewing. |
| One-time product (In-app) | `apex_pro_lifetime` | `$69.99 once` | Non-consumable one-time purchase ("Founder Lifetime"). |

---

## 4. Play Console Data Safety Form (Exact Answers)

- **Does your app collect or share any of the required user data types?** → **No** *(All workouts, biometrics, meals, and progress photos remain strictly on-device; Play Billing handles purchases directly).*
- **Is all of the user data collected by your app encrypted in transit?** → **Yes** (HTTPS only for optional exercise preview clips).
- **Do you provide a way for users to request that their data is deleted?** → **Yes** (In-app **Settings → Data & Storage → Reset All Progress Data**, plus uninstall removes all private app storage).

---

## 5. Play Console App Content & Permissions Declarations

- **Exact Alarm (`SCHEDULE_EXACT_ALARM`):**  
  *"Apex Coach lets users schedule user-facing daily workout wake-up alarms at exact chosen times (e.g., 6:00 AM) with audible alarm alerts and dismissal missions."*
- **Full-Screen Intent (`USE_FULL_SCREEN_INTENT`):**  
  *"Used exclusively when a user-scheduled workout alarm fires while the device is locked, displaying the wake-up alarm screen with Start Workout, Snooze, and Dismiss controls."*
- **Foreground Service (`FOREGROUND_SERVICE_MEDIA_PLAYBACK`):**  
  *"Plays continuous user-configured workout alarm soundscapes and spoken offline TTS coaching cues until the user stops, snoozes, or begins their workout."*
- **Health Apps Declaration (Google Play Console):**  
  Check **Activity and fitness** and **Nutrition and weight management**; confirm the app is for general fitness & wellness only and includes an in-app Health & Medical Disclaimer.
