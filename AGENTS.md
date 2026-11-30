# JajanYuks — Project Guide for AI coding agents

## What this app is
JajanYuks connects mobile street-food vendors (UMKM: cilok, bakso, drinks) with nearby buyers in real time.
- One Android app, two account types: **seller** and **buyer**.
- Seller: goes live → shares live location, menu, remaining stock. Can update status by voice (Indonesian).
- Buyer: sees live vendors nearby on a map, orders remotely, walks to the vendor to pick up.

## Team context
- The team is NEW to Kotlin. When you write code, explain non-obvious Kotlin/Compose concepts in 1–3 short sentences.
- Prefer simple, readable code over clever code. No advanced patterns unless needed.
- Make small changes. One feature per task. Run the build after each change.

## Stack
- Language: Kotlin. UI: Jetpack Compose + Material 3.
- Min SDK 26. Target SDK: latest stable.
- Build: Gradle Kotlin DSL (`build.gradle.kts`) + version catalog (`gradle/libs.versions.toml`). Always add dependencies through the version catalog. Use current stable versions.
- Architecture: MVVM. `ViewModel` + `StateFlow` for UI state. Coroutines for async work.
- Dependency injection: manual (simple `AppContainer` class). Do NOT add Hilt unless the team asks.
- Navigation: Navigation Compose.
- Maps (prototype): MapLibre Android SDK with OpenFreeMap tiles (`https://tiles.openfreemap.org/styles/liberty`) — free, no API key, no billing. Wrap `MapView` in Compose with `AndroidView`. Google Maps comes later.
- Location: `FusedLocationProviderClient` inside a foreground service (type `location`).
- Backend: Firebase (Authentication + Cloud Firestore) via the Firebase BoM. Live updates use Firestore snapshot listeners. Config comes from `app/google-services.json` (git-ignored; download it from the Firebase console).
- Speech: the system speech screen (`RecognizerIntent`, locale `id-ID`); the seller can also type. The text goes to Gemini via Firebase AI Logic (called from the app), which returns structured JSON. The seller confirms before it is saved.
- Auth: email + password only (no phone OTP for the demo).

## Package structure
```
com.amdg.jajanyuks
├── data/          # repositories, Firestore calls, data models (DTOs)
├── domain/        # plain Kotlin models used by the UI (Vendor, MenuItem, Order)
├── location/      # foreground service and location helpers
├── speech/        # speech recognition helpers
├── ui/
│   ├── seller/    # seller screens + ViewModels
│   ├── buyer/     # buyer screens + ViewModels
│   ├── auth/      # login / register
│   ├── components/# shared composables
│   └── theme/
└── AppContainer.kt
```

## Rules
- Never commit secrets. API keys (e.g. a future Google Maps key) go in `local.properties` and are read through the Secrets Gradle Plugin. `google-services.json` is not committed either.
- Firestore: every collection must be covered by Security Rules (`firestore.rules`). No open test-mode rules. A seller can only edit their own vendor document.
- Demo build: email + password only. Do NOT store KTP images or KTP numbers until the production identity design (see Decisions) is built.
- Location updates: send at most every 10–20 seconds or after ~20 m of movement. Not every second.
- Start the location foreground service only when the seller taps "Go Live" while the app is visible. Request only "while using the app" location permission.
- Strings shown to users: Indonesian, in `res/values/strings.xml`. Code and comments: English.

## Commands
- Build: `./gradlew assembleDebug`
- Install on connected phone: `./gradlew installDebug`
- Unit tests: `./gradlew test`
- Lint: `./gradlew lint`
- Deploy Firestore rules (after changing `firestore.rules`): `firebase deploy --only firestore:rules`

## Plan
Demo deadline: 2026-11-30. Full plan: https://claude.ai/artifact/Kk2fwDCTvCc3NmhAnqArFY
- Sprint 1 (Nov 19–21): live location, see below.
- Sprint 2 (Nov 22–24): email sign-up with role, seller menu with stock, buyer vendor list/detail (1 km radius).
- Sprint 3 (Nov 25–27): remote order (seller must accept), voice status via Gemini.
- Sprint 4 (Nov 28–30): order-ready notification, bug fixes, demo video.

## Decisions
- Demo build: email + password auth only. Buyer radius: 1 km. Every order needs seller acceptance (pending → accepted → ready / cancelled).
- Voice parsing: Gemini via Firebase AI Logic, called from the app.
- Identity, production design (decided 2026-11-28; in the proposal, NOT built; needs the Blaze plan):
  - Sellers: KTP photo + selfie uploaded to Cloud Storage (owner can upload, no client can read). A Cloud Function checks it (admin review or a licensed e-KYC service matching the NIK with Dukcapil).
  - The function encrypts the NIK with a Cloud KMS key (AES-256) and stores only the ciphertext in a private collection closed to all clients, plus a keyed hash of the NIK so one KTP can't verify two seller accounts. Photos are deleted after the decision; the vendor doc gets `verified = true` (buyer-facing badge).
  - The key lives in Cloud KMS, never in the app or a file: only the function's service account may use it, every use is logged, rotated yearly.
  - Buyers: email sign-up, then link a phone number via Firebase phone sign-in (SMS code) to the same account. The number stays in Firebase Auth and is never shown to sellers.
  - Consent screen and retention follow UU No. 27/2022 (PDP); closing an account deletes the encrypted record.
- Future development (proposal only): hotspot requests. A buyer requests a vendor where they are (optional food type); requests are grouped into geohash-7 cells (~150 m) and expire after 2 h; vendors see cells with ≥ 3 open requests as a heatmap; counts only, never who asked; one open request per buyer.
## Proposal documents (status 2026-11-28)
- `docs/docs_proposal_revised.docx`: the team proposal with Claude's edits as tracked changes (author "Claude"), aligned to the built app and the decisions above. Includes the 2.2 user journey image and a written 3.3 (system flow + data sources table).
- Technical proposal (detailed): https://claude.ai/artifact/4ULLvCcqj13rLuoQxXph9i — Section 6 = testing plan (answers the jury's "test the automatic update" feedback), Section 9 = security + identity design, Section 10 = limits + hotspot.
- Diagrams: `docs/architecture.svg` and `docs/user-journey.svg` are the sources; PNGs are rendered at 2x with headless Chrome. Keep them in sync with the decisions.
- Competition rules: `docs/Handbook STACK 2026 (1).pdf` (password-protected; `pdftotext` reads it). Semifinal submission (proposal PDF + 2-min video) is due 2026-11-30 23:59 WIB; Top 10 announced 7 Dec; product improvement 7-16 Dec; Final Day 19 Dec in Bandung.
  - Proposal: max 10 content pages (cover, references, declaration excluded), English, A4, 11-12 pt, 1.15 spacing, 2.5 cm margins; signed Declaration of Originality as an appendix.
  - Rule: planned features must never read as completed; simulated or unfinished parts must be labelled. Material AI assistance (Claude Code for the app, Claude for proposal drafting) must be disclosed in the proposal and the README.
- Team roles: Brian Nicholas T. (leader, technical lead), Jonathan Vincent H. (market research, proposal), Michaela Jonea (UI, branding). All have a technical background.
- Done in the proposal: References (17, numbered IEEE style, cited in the text; sources in `references/`: BPS F&B statistics 2024, IIED/Hivos Bandung street vendors 2019, JTIIK 2024 pedagang keliling app) plus an AI-assistance disclosure note, 2.1-2.2 aligned with the app, 2.2 user journey image, 3.3 written, 4.1 milestones and progress, 4.2 member contributions. KTP/phone verification is worded as planned everywhere (text and both diagrams).
- Still open:
  - Empty sections: 4.3 Planned Final Day Tasks (handbook asks for 2-3 substantive tasks), 5.1 Validation Approach and Early Testing (use technical doc Section 6), 5.3 Risks, Privacy and Sustainability (use technical doc Sections 9-10), signed Declaration of Originality appendix.
  - Page budget: the Word file is already 9 pages before those sections; trim to stay within 10 content pages.
  - Real-phone field test F1-F8 not run; semifinal video not recorded.
  - The user journey image is small on an A4 page; a top-to-bottom version would read better.

## Firestore data model
- `users/{uid}`: `role` (seller/buyer), `name`, `email`. Owner reads/writes own doc.
- `vendors/{vendorId}`: `ownerId`, `name`, `isLive`, `location` (GeoPoint), `statusText` (set by voice, shown to buyers), `updatedAt`. The 1 km filter runs on the phone (`domain/Nearby.kt`); add a geohash query only if live vendors grow past a few hundred. Signed-in users read; only `ownerId` writes.
- `vendors/{vendorId}/menu/{itemId}`: `name`, `price`, `stock`. Signed-in users read; only vendor owner writes.
- `vendors/{vendorId}/ratings/{orderId}`: `stars` (1-5), `createdAt`. Doc id = order id, so one rating per order. Signed-in users read; only that order's buyer creates it, only when the order is COMPLETED; no update or delete. No buyer id stored (ratings anonymous). Average computed on the phone (`domain/Rating.kt`).
- `orders/{orderId}`: `vendorId`, `vendorName`, `buyerId`, `buyerName`, `items` (item id, name, price, qty), `status`, `createdAt`. Buyer and vendor owner read; buyer creates; owner updates status.
- Order flow: PENDING → ACCEPTED → READY → COMPLETED; a PENDING order can be CANCELLED (seller rejects or buyer cancels).
- Stock is decremented in a Firestore transaction when the seller accepts (`OrderRepository.accept`), because only the seller may write their menu. Stock never goes below 0.

## Current milestone (semifinal, due 2026-11-30)
Core loop is built and tested on emulators. Ratings (2026-11-29) are built and unit-tested and their Security Rules are deployed, but they are not yet tried in the app. Next: real-phone test of the live location update, the semifinal video, and the open proposal sections (GitHub issues #1-#9).
