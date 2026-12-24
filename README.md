# EventDesk Pro

> **PLAN • MANAGE • DELIVER**  
> An offline-first, Pan-India Event Management Operating System built natively with **Kotlin**, **Jetpack Compose**, and **Room Database (v7)** — featuring end-to-end catering, stock & challans, finance & P&L, logistics, printing, 8 Indian languages, and a zero-server triple-mode sync engine.

---

## ✨ Key Highlights

- **Offline-First & Zero Server Cost:** Runs smoothly on local Room SQLite (`v7`) with lossless migration history across all 6 development groups.
- **Adaptive Dual Glassmorphism UI:** Switch between **Banquet Dark Glass** (Deep Obsidian-Navy `#0B0F1A` & Metallic Champagne Gold `#D4AF37`) and **Outdoor Daylight Glass** for bright sunlight readability.
- **Privacy Eye (👁️) & Field Calculator:** Instantly mask all currency values (`₹••••••`) next to clients or staff, with a built-in quick calculator (`+18% GST`).
- **Owner Supreme Control & RBAC Locks:** Seamless switching between Owner Workspace (**Manager ⇄ Field Mode**) and privacy-locked Supervisor Sub-IDs (Permanent Staff or 48-hour Temporary Event Codes).
- **3-Tier Non-Destructive Hide/Unhide Toggles:** Enable or disable business modules globally, per event, or at the sub-feature level (`⚙️`) without ever deleting saved data.
- **8-Language Pan-India Support:** Separate UI and Share/PDF language selectors for **English, Bengali, Hindi, Odia, Tamil, Telugu, Kannada, and Malayalam**.

---

## 📦 Core Modules

### 1. Foundation, Control Room & RBAC
- Luxury splash screen and custom gold `ED` monogram adaptive launcher icon.
- Owner Control Room with circular collection progress ring, urgent action strip (return deadlines, petty cash approvals, stock clashes), and live KPIs.
- Editable **Zero-Constant Master Library** for event categories, checklists, recipes, and calculation rules.

### 2. Catering, Recipe Studio & Auto Grocery Engine
- **3 Catering Modes:** Full Catering, Labor Contract, and Outsourced Vendor.
- **Service Styles:** Buffet, Sit-Down (batch tracker), and Hybrid calculations for staff, tables, chairs, and crockery.
- **Auto Grocery Scaling:** Veg/Non-Veg split, smart unit merging across dishes, 5-shop WhatsApp dispatch lists, and auto-suggested fuel/consumables.
- **Delta Extra-Guest List:** Lock the base shopping list and generate incremental emergency lists for last-minute extra guests.
- **Own Pantry & Leftover Settlement:** Deduct available pantry stock automatically and settle leftovers via vendor return, pantry move, or client handover.
- **Append-Only Plate Counter & Profit Radar:** Live `+50/+10/+1/-5` plate tracking and real-time Owner-only per-plate costing and margin analysis.

### 3. Unified Own vs. Rented Stock & PDF Challans
- Toggleable **Own Godown Stock** mode (hide seamlessly for 100% vendor-rented workflows).
- **Double-Booking Date Conflict Radar** with configurable cleaning buffer days.
- **Auto Shortage-to-Rent Split:** Automatically splits required quantities into Own Allocated vs. Shortage to Rent.
- **4-Way In-Out Challans:** `OWN_DISPATCH`, `OWN_RETURN`, `VENDOR_IN`, and `VENDOR_RETURN` with partial return tracking, return deadline alerts, and damage/missing photo penalties.
- **Native 8-Language PDF Challans** built with Android `PdfDocument` and `StaticLayout` for 1-tap WhatsApp sharing.

### 4. Finance, Udhaari, Petty Cash & P&L
- **Auto-Aggregated Client Billing:** Base package + auto extra plates + client damage recovery + synced lodging/travels/printing add-ons − discount + optional GST.
- **Vendor Udhaari (Payables):** Consolidated tracking across catering, rented stock, lodging, travels, and printing.
- **Supervisor Petty Cash Wallet:** Float tracking (`Received − Spent = Balance`) with photo receipt uploads and Owner approval guard (`PENDING_APPROVAL` → `APPROVED` / `REJECTED`).
- **Staff Attendance & Wages:** Shift logs, overtime, advances, and settlement tracking.
- **Native 8-Language PDF Quotations & Final Invoices** via `FileProvider`.

### 5. Logistics, Printing & Checklists
- **Guest & VIP Manager:** RSVP, side tags, diet tags, and arrival/departure schedules.
- **Hotel Room Matrix:** Floor accessibility tags (`Ground Floor`, `Lift Access`), extra mattress counts, room service extras, and checkout alerts.
- **Travels & Fleet Radar:** Chronological pickup/drop timelines, driver call/WhatsApp trip sheets, and Toll/Bhatta petty cash receipt logging.
- **Printing & Branding:** Dual-rate (`Sq.Ft` vs. `Per-Piece`) calculator, 5-stage workflow tracker, and **Proof Approval Safety Guard** before sending to press.
- **Universal Event Checklists:** Editable templates for rituals, venue setups, corporate AV, and public permissions.

### 6. Triple-Mode Server-Free Sync Engine (`SyncCoreEngine`)
- **AES-256-GCM Encrypted `.evtsync` Packs** with strict **RBAC Export Filtering** (strips all owner rates, quotations, and profit data before leaving the owner's device).
- **Conflict-Safe Merging:** Append-only UUID deduplication for logs/ledger entries, `updatedAt` Last-Write-Wins for mutable records, and SHA-256 deduplication for **~150 KB compressed photos**.
- **3 Active Server-Free Transports:**
  1. **WhatsApp `.evtsync` Packs** with 1-tap `ACTION_VIEW` auto-import preview.
  2. **Local Wi-Fi QR Sync Server** (0 MB internet required, PIN + Sub-ID verified 2-way exchange).
  3. **Own Google Drive (BYOC)** background sync via `WorkManager` (`drive.file` scope).
- **Cloud-Ready Architecture:** Dormant `CloudDatabaseTransport` stub (`ENABLE_CLOUD_BACKEND = false`) wired to the unified `SyncTransport` interface for future Supabase/PostgreSQL activation without refactoring UI or DAOs.

---

## 🛠️ Tech Stack

| Layer | Technology |
| :--- | :--- |
| Language & UI | Kotlin, Jetpack Compose, Material 3 |
| Database | Room (SQLite) `v7` with lossless migrations |
| Async & Background | Kotlin Coroutines, Flow, WorkManager |
| PDF Engine | Android Native `PdfDocument`, `StaticLayout`, `FileProvider` |
| Sync & Security | AES-256-GCM (`javax.crypto`), PBKDF2, SHA-256, Embedded Local HTTP Server, ZXing QR |
| Build & CI/CD | Gradle, AGP, R8/ProGuard, GitHub Actions |

---

## 🚀 Automated Release APK (GitHub Actions)

This repository includes `.github/workflows/build-release-apk.yml` for automated, zero-secret signed **Release APK** builds:

1. Push changes to `main` (or manually trigger **Run workflow** under the **Actions** tab).
2. GitHub Actions compiles the project with R8 minification & resource shrinking enabled and signs the APK with an ephemeral RSA 2048 keystore.
3. Download the latest `EventDeskPro-Release-Build<run>.apk` directly from **Releases** or workflow **Artifacts**.

> **Note for testers:** Because each automated CI run uses a fresh keystore when no secrets are configured, uninstall any older CI-built APK before installing a newer build on your device. For Play Store publishing, configure a permanent release keystore in GitHub Secrets.

---

## 📄 License

Private / Proprietary — All rights reserved for **EventDesk Pro**.
