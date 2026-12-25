# Apex Coach — $0 Pre-Launch Beta & 12-Tester Play Store Checklist

You can start recruiting real beta testers **today for $0** using direct APK sharing, and carry those same testers straight into Google Play's **12-tester / 14-day Closed Testing** track once you pay the $25 Play Console fee.

---

## Phase 0: $0 Pre-Launch Direct APK Beta (Start Today)

1. Export the signed APK from AI Studio's Build/Export menu (R8 shrinking + resource shrinking run automatically in release builds).
2. Host `play_store_launch_kit/docs/index.html` and `privacy.html` for free on **GitHub Pages** (see `SWAHILI_STORE_AND_GROWTH_PACK.md` for the 60-second setup).
3. Send the Swahili or English WhatsApp invite script from `SWAHILI_STORE_AND_GROWTH_PACK.md` to 15–20 gym friends and collect their Gmail addresses now so your Play Store Closed Beta list is already full on Day 1.
4. Ask testers to share their **Victory Card** or **Streak Progress Card** on WhatsApp Status / Instagram Stories and tap **Settings → Send Beta Feedback** (pre-addressed to `bestfurniture110@gmail.com` with their phone model & Android version).

---

## Phase 1: Export & Upload Signed Release Bundle (Play Console Day 0)

1. Export the signed Android App Bundle (`.aab`) from AI Studio's Build/Export menu (release build uses R8 shrinking + resource shrinking automatically).
2. Paste your live GitHub Pages `privacy.html` URL into **Play Console → Policy → App content → Privacy policy**.
3. Fill out **App Content** declarations using `PLAY_STORE_LISTING.md` (and copy the Kiswahili store listing from `SWAHILI_STORE_AND_GROWTH_PACK.md` under **Store presence → Translations → Swahili**):
   - Privacy Policy URL
   - Ads declaration → **No, my app does not contain ads**
   - Content rating (IARC) → Everyone
   - Target audience → 13+
   - Data Safety → No data collected or shared
   - Health apps declaration → Activity & fitness + Nutrition
   - Alarms / Full-screen intent / Foreground service (`mediaPlayback`) notes
4. Create the 3 Play Billing products under **Monetize → Products**:
   - `apex_pro_yearly` (Subscription + 7-day free trial)
   - `apex_pro_monthly` (Subscription)
   - `apex_pro_lifetime` (One-time product)
5. Add yourself + 2 trusted friends under **Setup → License testing** so you can test Pro checkout & Restore Purchases with Google Play test cards (zero real charges!).
6. Upload your `.aab` to **Testing → Closed testing → Alpha / Closed Beta** and submit for initial review.

---

## Phase 2: Recruit & Retain 12+ Testers for 14 Days

**Tip:** Recruit **16–18 testers** (not exactly 12) so if 2–3 people uninstall early, you never drop below the 12-tester threshold!

### Ready-to-Send Tester Invite Message (WhatsApp / Telegram / Discord)
> Hey! I'm launching my Android fitness app **Apex Coach** on Google Play and need 15 beta testers for 14 days.  
> It has offline voice coaching (Military Drill, Boxing Cornerman, Kind Coach, etc.), wake-up workout alarms with Shake/Math dismiss missions, PR tracking, muscle recovery heatmap, and simple protein logging.  
> **All I need:**  
> 1. Send me your Gmail address (the one linked to Google Play).  
> 2. Tap the Play Store opt-in link I send you, install the app, and try 1 workout + test the alarm preview.  
> 3. Keep it installed for 14 days and tell me one thing you liked or would improve!  
> Thanks a ton — I'll gift you Founder access when we launch.

---

## Phase 3: Real-Device Pre-Launch QA Matrix (Test All 12 Flows!)

Check off every single flow on a physical Android phone during your closed beta:

- [ ] **1. Onboarding & Aha! Voice Step:** Complete all 6 steps; tap all 5 coach personas on Step 5 and confirm spoken offline voice plays with your first name.
- [ ] **2. End-of-Onboarding Soft Paywall:** Confirm Annual / Lifetime / Monthly prices load from Google Play Billing (using License Tester account), tap **"Continue Free"** to confirm clean dismissal without friction.
- [ ] **3. License-Test Purchase & Restore:** Open **Settings → View Pro Plans**, complete a test-card purchase, confirm badge updates to Active Pro, then tap **Restore Purchases**.
- [ ] **4. Lock-Screen Workout Alarm:** Schedule a 15-second quick test alarm in **Settings → Reminders**, lock the phone screen, verify full-screen alarm wakes screen, rings, and shows persistent notification.
- [ ] **5. Shake 15× & Wake-Up Math Missions:** Switch Dismiss Mission in **Settings → Reminders** to `Shake 15×` and `Math`, fire a test alarm, confirm `STOP & EXIT` stays locked until mission completes while `START WORKOUT NOW` launches training cleanly.
- [ ] **6. Active Workout + PR + Victory Card:** Complete a session, increase weight to trigger a real-time **NEW PR** voice celebration, and tap **Share Victory Card** to confirm crisp 1080×1350 PNG sharing.
- [ ] **7. Shareable Streak & Weekly Grade Card:** Open **Progress**, tap **Share Streak Card** inside the Streak & 14-Day Log panel, and confirm WhatsApp / Instagram share sheet receives the rendered PNG cleanly.
- [ ] **8. Full Swahili Localization Pass:** Switch **Settings → App Language** to `Kiswahili`, verify Onboarding, Pro Paywall, Progress, Settings, and a 15-second Lock-Screen Alarm all render naturally in Swahili with zero clipped text.
- [ ] **9. Muscle Recovery Heatmap & Photo Slider:** Open **Progress**, verify 6-zone heatmap reflects the trained muscle as `Fatigued`, import 2 sample photos via zero-permission Photo Picker, and drag the Before/After comparison slider.
- [ ] **10. Saved Go-To Meals & Protein Gap Helper:** Open **Food Guide**, save a custom meal, log it in 1 tap, and tap a Protein Gap Helper suggestion.
- [ ] **11. Home Screen Widget & Beta Tools:** Add the **Apex Coach** home screen widget, then test **Settings → Send Beta Feedback** (pre-filled diagnostics) and **Invite a Training Friend** share intent.
- [ ] **12. Backup, Restore & Storage Hygiene:** Export a `.json` backup, clear exercise cache, verify light & Obsidian Dark modes both have sharp contrast on every card.

---

## Phase 4: Production Access Application (Day 14+)

When Google Play prompts you to answer the Production Access questionnaire after 14 days of closed testing:
- Share the real feedback you collected from your beta testers (e.g., alarm volume/dismissal clarity, voice speed preference, dark mode contrast, workout timer usability).
- Note the concrete fixes/improvements made during testing and confirm zero crashes in **Android Vitals**.
- Once approved, promote your verified Closed Testing release straight to **Production**!
