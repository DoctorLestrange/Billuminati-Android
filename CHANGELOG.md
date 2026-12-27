# Changelog

All notable changes to **Billuminati for Android** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.3.0] - 2026-12-27

### Added
- **New Billuminati Brand Identity & Adaptive Icons**:
  - Added vector brand assets (`assets/billuminati_logo_icon.svg` and `assets/billuminati_logo_banner.svg`).
  - Regenerated crisp `ic_billuminati_icon.png` (`512×512`, 8× smaller), Android 8+ adaptive launcher icons (`mipmap-anydpi-v26/ic_launcher.xml` & `ic_launcher_round.xml`), `drawable-nodpi/ic_launcher_foreground.png`, and legacy `mdpi`–`xxxhdpi` mipmaps on a `#FAFAFA` drafting-paper background.
  - Updated in-app brand marks in the Top App Bar, cold-start Loading Screen, Welcome Dialog, and Settings About card.
- **Loading Screens & Progress Indicators**:
  - Added branded `BilluminatiLoadingScreen` while Room loads initial ledger data on cold start.
  - Added inline spinners for async seller logo decoding/processing and invoice saves, linear progress bars for JSON backup export/import, and a top progress indicator while regenerating an existing PDF preview.
- **Dual-Source Logo Picker with Permission Fallback**:
  - Added shared `rememberLogoPicker` offering **Photos & Gallery** (`PickVisualMedia`) and **Browse Files** (`OpenDocument` / `GetContent` fallback), with scoped read-only media permissions (`READ_MEDIA_IMAGES`, `READ_MEDIA_VISUAL_USER_SELECTED`, `READ_EXTERNAL_STORAGE` on API ≤ 32) requested on demand with automatic retry on `SecurityException`.

### Changed
- **Major Performance Overhaul**:
  - Decoupled `ledgerSnapshot`, `catalogFlow`, `defaultsFlow`, and `invoiceCountFlow` in `BilluminatiViewModel` so searches, theme toggles, catalog edits, and seller default updates never recompute GST summaries.
  - Added an in-memory `ConcurrentHashMap` JSON parse cache in `BilluminatiRepository` so editing one invoice does not re-parse all other invoices.
  - Replaced the full-screen vector `Path` drafting grid with a single repeated `24dp×24dp` `BitmapShader` quad inside a GPU-cached `graphicsLayer()` sibling box.
  - Switched `SellerLogoThumbnail` to O(1) compact cache keys (`LruCache` size 8), collapsed Bank & UPI details by default in Settings, memoized Dashboard card metadata, and tightened tab transitions (`90/70ms`).
- **Modernized README Overhaul**: Refreshed `README.md` with the new banner, clean badges, quick navigation, scannable feature matrix, and updated privacy/permissions table.

### Fixed
- **Logo Loading Reliability**: Refactored `LogoProcessor.processLogoUri` to read picked URIs in a **single bounded pass** (with `openFileDescriptor("r")` fallback) instead of opening the URI three separate times, eliminating one-shot provider failures and triple-fetch latency.

## [0.2.2] - 2026-12-27

### Changed
- **Package & Brand Identity**: Renamed Kotlin package, namespace, and `applicationId` to `com.doctorlestrange.billuminati` and updated author/license attribution to **DoctorLestrange**.
- **Production Release Hardening**:
  - Removed leftover template files (`metadata.json`, `.env.example`), unused Gradle plugins (`secrets`, `google-services`), and commented-out unused dependencies.
  - Enabled R8 minification (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`) for release builds with updated ProGuard keep rules.
  - Switched debug builds to Android's standard default debug keystore and made release signing resilient with optional `KEY_ALIAS` support in GitHub Actions (decoding keystores strictly into `$RUNNER_TEMP`).
- **Backup & UX Reliability**:
  - Added atomic `toggleDarkTheme()` in DataStore and off-main-thread `suspend buildBackupJson()` reading fresh Room snapshots.
  - Added `launchSingleTop = true` on editor/preview navigation, editor draft cleanup on Back exit, whitespace-stripping on GSTIN/IFSC input fields, `application/octet-stream` MIME fallback for JSON backup imports, cached `ImageBitmap` wrappers in PDF Preview, keyboard/nav-bar insets in `PdfSettingsBottomSheet`, and delete confirmation dialogs on Catalog presets.
  - Added `wasDirty` protection in Settings so external Room updates do not overwrite unsaved Business Profile edits.

### Fixed
- **Partial JSON Backup Tax-Split Bug**: Fixed `BackupSerializer` so web/partial JSON items specifying `taxPercent` (e.g. `5%` or `0%`) without explicit `cgstPercent`/`sgstPercent`/`igstPercent` no longer get overwritten with Kotlin's `9/9/18` defaults.
- **PDF Atomic Writes & Long Notes Pagination**: `InvoicePdfGenerator` now writes via a temp file + atomic rename and paginates long `notes`/`termsAndConditions` line-by-line so text never clips past the bottom margin.
- **Structured Concurrency**: Stopped `LogoProcessor`, `PdfExportHelper`, and `InvoicePdfGenerator` from swallowing `CancellationException` inside `runCatching` blocks.
- **Stale PDF Error State**: Cleared `currentPdfFile` and `renderedPages` when PDF generation/rendering fails so Share/Print/Save never export a stale file.

## [0.2.1] - 2026-11-27

### Added
- **Edit Catalog Presets**: Tap any saved catalog card or its Edit button to modify product name, HSN/SAC, packaging unit, inclusive rate, or GST slab in place.

### Changed
- **App-Wide Smoothness & Frame Performance**:
  - Scoped state collection per navigation destination in `MainActivity` so typing in the Invoice Editor or searching the ledger no longer recomposes the root host, top bar, or background grid.
  - Offloaded Room JSON mapping, metrics aggregation, and backup serialization onto `Dispatchers.Default`, and precomputed invoice ledger summaries off the main thread.
  - Cached the `24dp` square-ruled drafting grid into a single `Path` via `drawWithCache`, added async + LRU-cached seller logo decoding, reused `ThreadLocal` date formatters, added `LazyColumn` `contentType`, and tightened screen transitions to 140ms.

### Fixed
- **Removed Extra Top Space on Invoice Editor & PDF Preview**: Eliminated double `WindowInsets` (`statusBars` and `navigationBars`) between the host `Scaffold` and full-screen child `Scaffold`s, and tightened spacing above the Invoice Details / Invoice Number card.

## [0.2.0] - 2026-11-27

### Added
- **Versioned App Identity & About Card**: App version (`v0.2.0`, build `2`) now displays cleanly in Settings and the Welcome dialog via `BuildConfig`.
- **Mobile-First Invoice Editor & Line Item Sheet**: Redesigned phone layout into focused **`Details` · `Items` · `Totals`** tabs with a sticky Save/Total action bar and a dedicated slide-up **Line Item Editor** bottom sheet.
- **Compact Ledger Overview**: Streamlined Dashboard KPI summary card with tappable `Paid`, `Pending`, and `Overdue` status counters and collapsible filter controls for small vertical screens.
- **Automated Versioned GitHub Releases**: CI now automatically publishes installable `Billuminati-v0.2.0.apk` and `SHA256SUMS.txt` artifacts under the matching `v0.2.0` GitHub Release tag.

### Changed
- **Pre-Tax Discount Parity with Billuminati Web**: Per-item and invoice-level discounts are now calibrated before GST so that the final post-tax total reduces by the exact entered rupee discount while preserving accurate CGST/SGST/IGST slab breakdowns.
- **Unique Android Application ID**: Updated `applicationId` to `com.aistudio.billuminati.gstapp` for clean device installs and distribution.

### Fixed
- **Backup & Persistence Hardening**:
  - Atomic `@Transaction` backup imports with automatic line-item ID deduplication and 25 MB payload guards.
  - Null-tolerant JSON backup parsing so Billuminati Web backups containing explicit `null` fields import cleanly without errors.
  - DataStore `IOException` recovery and Room point-read queries (`getInvoiceById`, `getBusinessDefaultsOnce`).
- **PDF, Print & Logo Reliability**:
  - Prevented trailing blank pages on long terms/notes and enabled UPI-only Bank/Payment blocks in generated PDFs.
  - Matched `PrintManager` media size to the invoice's paper size and orientation, added SAF `"wt"` overwrite truncation, and attached `ClipData` URI grants for Share intents.
  - Added image magic-byte validation and `inSampleSize` bounds decoding to `LogoProcessor` to guard against corrupt inputs and OOM crashes.
- **Editor & Preview Stability**:
  - Added mutex guards against rapid double-saves, atomic PDF settings updates, zoom reset on paper/orientation changes, retry action on PDF render errors, and paste-safe numeric input sanitization.

## [0.1.0] - 2026-11-21

### Added
- **Initial Native Android Release**: Built natively in Kotlin, Jetpack Compose, Material Design 3, Room SQLite, and Jetpack DataStore with zero WebView wrappers.
- **Indian GST Billing Engine**: Support for `CGST + SGST`, `IGST`, and `GST Exempt` regimes, bidirectional tax-inclusive/exclusive pricing, fractional quantities, optional round-off, and Indian Amount in Words.
- **Native `IBM Plex Serif` PDF Studio**: Direct vector PDF rendering (`PdfDocument` / `StaticLayout`), interactive pinch-to-zoom preview, customizable paper/margin/accent settings, and zero-permission Save, Share, and Print.
- **Offline Ledger, Catalog & Portable Backups**: Reusable HSN/SKU catalog presets, EXIF-normalized `512×512` seller logo processing, and cross-platform JSON Backup & Restore.
