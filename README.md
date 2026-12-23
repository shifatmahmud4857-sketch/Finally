# Bill Collect — WiFi / ISP Bill Collection App

Offline-first Android application (Kotlin + Jetpack Compose + Material 3 + Room + DataStore) for WiFi / ISP monthly bill collection, office handover tracking, reports, PDF export, and local monthly reminders.

- **App Name:** Bill Collect
- **Tagline:** WiFi / ISP Bill Collection
- **Application ID:** `com.aistudio.billcollect.shfbnk`
- **Languages:** বাংলা (BN) & English (EN) — live switch in header & Settings
- **Developer:** Shifat Mahmud
- **Contact:** `01859214857`
- **Location:** Banskhali, Chittagong, Bangladesh

## Strict Business Rules (DO NOT BREAK)

1. **NO Customer Mobile Number** field anywhere in the app or database.
2. **NO Customer Due Bill (বকেয়া বিল)** tracking or customer due notifications anywhere.
3. **NO Old Bill History** shown on the **New Bill Collection** screen (`NewBillScreen`).
4. **DO KEEP Office Handover Pending (`অফিসে জমা বাকি`)** — this tracks collected cash not yet handed over to the office (never customer dues).
5. **Customer ID Prefix:** Locked `DI-` prefix (`CustomerIdInputField` with solid navy `DI-` block on the left and clean white numeric input on the right, placeholder `001`). Users only enter digits; duplicate IDs are prevented.
6. **Fixed 9 Service Areas (Dropdown):**
   1. বণিক/লস্কর পাড়া
   2. পাইরাং
   3. চিন্নি পুকুর
   4. নেয়াজর পাড়া
   5. মিয়ার বাজার
   6. চুম্মা পাড়া
   7. নোয়া পাড়া
   8. বাহার উল্লাহ
   9. ফকিরা মুড়া বালুর চর
7. **Monthly Bill Amount Dropdown:** `500`, `600`, `700`, `800`, `900`, `1000`, and `Custom Amount`.
   - **Default selected amount in New Bill:** `500` (resets to `500` on form clear/save).
8. **Footer on Every Page:**
   ```
   Developer By
   Shifat Mahmud
   Contact: 01859214857
   ```

## Core Features

- **Login & Security:** Local username/password login (default first-time: `admin` / `1234`, PIN: `1234`), encrypted **Remember Username & Password** checkbox (Android Keystore AES-GCM), 4-digit PIN lock screen with password fallback, change password/PIN, logout, and configurable auto-lock timer (`30s`, `1m`, `2m`, `5m`, `10m`, `15m`, `30m`, `1h`, `Never`).
- **Dashboard:** Navy/royal blue gradient hero card, `BN / EN` switch, 9 reactive database metrics, quick action buttons (**নতুন বিল**, **অফিসে জমা**, **খরচ যোগ**), active reminders indicator.
- **Navigation:** Persistent 4-tab bottom navigation (`Dashboard`, `New Bill`, `Office Handover`, `All Bills`) + Sidebar drawer (`Dashboard`, `New Bill Collection`, `All Bills`, `Daily Report`, `Monthly Report`, `Customer History`, `Yearly History`, `Office Handover`, `PDF Reports`, `Expenses`, `Settings`).
- **New Bill Collection:** Auto-loads existing customer details on `DI-XXX` input, prevents duplicate same-date bills, warns on same-month duplicates, automatically schedules next month's reminder (1 day before next month's date).
- **Automatic Monthly Notifications:** Local `AlarmManager` + `ReminderReceiver` + `BootReceiver` (survives reboot) with `POST_NOTIFICATIONS` permission handling on Android 13+.
- **Office Handover:** Date picker, per-bill persistent tick checkboxes, 6-stat Daily Closing Report, and full handover audit history.
- **All Bills & Details:** Search by ID/name, filter by area/date/month/year, tap to view/edit/toggle handover/soft-delete.
- **Customer History:** Search by `DI-` ID, add/edit/soft-delete customer, view next reminder date and full chronological payment history.
- **Daily, Monthly & Yearly Reports:** Dynamic summaries plus Compose `Canvas` monthly bar chart in Yearly History.
- **Expenses:** Add/edit/soft-delete expenses (date, category, description, amount) with monthly totals.
- **PDF Reports:** Built-in `PdfDocument` generator with bundled Bengali font (`Hind Siliguri`) for Daily, Monthly, Yearly, Office Handover, and Customer History reports — supports Save (SAF), Share (`FileProvider`), and Print (`PrintManager`).
- **Edit & Delete History:** Full audit log of edits and soft-deleted records with one-tap **Restore**.
- **Database Backup & Restore:** Full JSON export/share/import (SAF) covering all Room tables and app settings (saved login password is never exported in plain JSON).

## GitHub Actions APK Build

Workflow: `.github/workflows/build-apk.yml`
- Builds `Bill-Collect.apk` on every push to `main`/`master` or manual `workflow_dispatch`.
- Uploads the artifact (`Bill-Collect-APK`) under **Actions** and publishes a direct unwrapped **`Bill-Collect.apk`** download under **Releases → latest**.
- Never commit `debug.keystore` or `.env`; CI restores `debug.keystore` from `debug.keystore.base64`.

## How to Request Future Changes

Open this project in AI Studio (or import from GitHub) and write:
> `বাকি সব ঠিক রেখে [পেজের নাম] পেজে [কী পরিবর্তন করতে চান] করে দেন।`
