# PaisaTrack: personal auto expense tracker (Android)

Handover notes for Claude. Read this first in every session in this folder.

## What we are building
An Android app that reads bank SMS on the phone, pulls out each payment (amount, debit or credit, merchant, bank,
account) and shows spending by month and by category. Old SMS already on the phone are imported once on first launch
and grouped month by month. It is for the owner (Guru) and friends, shared as an APK file (not on the Play Store for now).

## Current status (2026-12-01)
- Mockup `docs/ui-mockup.html` **approved as-is** (green colour; budgets/subscriptions screen 7 = version 2).
- Version 1 code written (all screens except 7) and pushed (commit c1957a2). First GitHub Actions run (#1) passed:
  build + all unit tests. It was a debug build because the signing secrets were not added yet.
  Not yet tested on a real phone.
- The repo is public, so build status can be read without login:
  `https://api.github.com/repos/guru-1212/expenses-tracker/actions/runs` (+ `/check-runs/<job id>/annotations` for errors).
- Small to-do: CI warns that actions/checkout@v4, setup-java@v4 etc. run on deprecated Node 20; bump versions later.
- Signing key created **outside the repo** in `C:\intel(1)\paisatrack-signing\` (paisatrack.p12, PKCS12, alias
  `paisatrack`). `SECRETS-README.txt` there lists the 3 GitHub secrets: KEYSTORE_BASE64, SIGNING_STORE_PASSWORD,
  SIGNING_KEY_ALIAS. Never copy these files into the repo.
- Not committed / pushed yet (waiting for Guru's OK and the git name/email to use).
- Guru will give more setup details in this folder's sessions. Add them under "Setup from Guru" below.

## Where things are
- `app/src/main/java/com/paisatrack/sms/SmsParser.kt`: reads bank SMS (pure Kotlin). Tests: `app/src/test/.../SmsParserTest.kt`
- `sms/Categorizer.kt`: keyword → category, user rules. `sms/SmsImporter.kt`: reads old inbox SMS. `sms/SmsReceiver.kt`: new SMS.
- `data/`: Room database (Txn, MerchantRule), Repository (dedupe, self-transfer detection), Prefs.
- `ui/`: Compose screens (Onboarding, MoneyScreens = Home/History/Month, EditScreens = Detail/AddCash, SettingsScreen),
  AppRoot (navigation), Theme (mockup colours), Lock (fingerprint).
- `.github/workflows/build.yml`: builds APK on every push to main; with signing secrets it builds a signed release
  and publishes it on the GitHub Releases page; then runs unit tests.
- Versions: AGP 8.7.3, Kotlin 2.0.21, KSP 2.0.21-1.0.28, Room 2.6.1, Compose BOM 2024.12.01, Gradle 8.11.1 (no wrapper
  jar in repo; CI installs Gradle). compileSdk/targetSdk 35, minSdk 26.

## Decisions already made
- Name: **PaisaTrack**. Android only (iPhone cannot read SMS).
- Stack: **Kotlin + Jetpack Compose + Room (SQLite)**, Material 3. minSdk 26.
- **No INTERNET permission.** All data stays on the phone. This is a selling point; keep it.
- Permissions: `READ_SMS` (import old SMS), `RECEIVE_SMS` (catch new ones). Explain why on the welcome screen.
- Categories by local rules (keyword → category) + "always use this category for this merchant" learned from the user.
  No cloud AI (costs money and needs internet).
- Version 1 = mockup screens 1–6, 8, 9. Screen 7 (budgets, subscriptions) = version 2, unless Guru says otherwise.
- Total cost target: ₹0.

## Banks and SMS
- Guru's banks: **SBI, Axis, IPPB**. Uses **PhonePe and Google Pay**.
- PhonePe and GPay do not send payment SMS; the **bank** does. The bank SMS usually shows the *payee* UPI ID, not
  which app was used, so show "UPI" and only name the app when the SMS clearly says it.
- For friends, also support: HDFC, ICICI, Kotak, PNB, Bank of Baroda, Canara, Union Bank, IDFC First, Paytm Payments
  Bank, common credit card SMS, plus a generic fallback (Rs/INR/₹ amount + debited/credited/spent/paid words).
- Must handle: OTP and promo SMS (skip), duplicates (same amount + time + ref no.), self transfers between own accounts
  (mark as Transfer, not spending), refunds, credit card bill payments (do not double count).
- Parser must be plain Kotlin with **unit tests** using sample SMS (CI runs them). Sample SMS in tests must be fake or
  masked. **Never commit real SMS, account numbers or personal data.**

## Constraints (important)
- This is a **company laptop**: installing software (Android Studio, JDK, Android SDK) is not allowed. Java, the
  Android SDK and Android Studio are not installed. **Do not try to install them or work around the restriction.**
- So the code **cannot be compiled or run here**. The APK is built by **GitHub Actions** (workflow in
  `.github/workflows/`), and Guru downloads the APK from GitHub on the phone.
  Keep the code simple; after a push, check the Actions run (with `gh` if available) and fix build errors.
- Ask Guru before every commit and push.
- Git identity: the laptop's global git user is a work identity. Before the first commit, ask Guru which name and
  email to use for this personal repo and set it **only in this repo** (`git config user.name` / `user.email`,
  without `--global`).
- Signing: updates need the same signing key every time. Done with Git Bash's `openssl` (see status above).
  Never commit the keystore or passwords.

## Build plan (version 1)
1. Gradle project skeleton (Kotlin DSL, version catalog) + GitHub Actions workflow that runs unit tests and builds the
   APK, uploading it as a downloadable artifact.
2. SMS parser + unit tests (SBI, Axis, IPPB first, then the others, then the generic fallback).
3. Room database, first-time import of old SMS (with progress), new-SMS receiver, dedupe, self-transfer detection.
4. Screens from the mockup: welcome/permission, import progress, home, history (months), month list, payment
   detail/category, add cash expense, settings.
5. CSV export, dark mode, fingerprint lock.
6. Release signing + share the APK with friends.

## How Guru likes to work
- Explain in plain, simple language (still learning). Short answers, with steps.

## Setup from Guru
- (to be filled in)
