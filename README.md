<div align="center">

<img src="app/src/main/res/drawable/ic_billuminati_icon.png" alt="Billuminati Logo" width="96" height="96" />

# Billuminati for Android

**Offline-First Indian GST Tax Invoice & Billing Studio — Built 100% Native with Kotlin & Jetpack Compose**

*by [DoctorLestrange](https://github.com/DoctorLestrange)*

[![Release](https://img.shields.io/badge/Release-v0.2.2-18181B?style=flat-square&logo=github)](../../releases/tag/v0.2.2)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024–36)-18181B?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-18181B?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-18181B?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Storage](https://img.shields.io/badge/Storage-Room%20SQLite%20%2B%20DataStore-18181B?style=flat-square)](https://developer.android.com/training/data-storage/room)
[![Privacy](https://img.shields.io/badge/Network-100%25%20Offline-065F46?style=flat-square)](#privacy--permissions)
[![License](https://img.shields.io/badge/License-MIT-18181B?style=flat-square)](LICENSE)

</div>

---

## Download APK

Ready-to-install Android APKs (plus `SHA256SUMS.txt` verification checksums) are built and verified automatically by GitHub Actions on every push to `main` and every version tag (`v*`):

1. Open [**Releases -> Latest**](../../releases/latest).
2. Download **`Billuminati-v0.2.2.apk`** onto your Android 7.0+ (API 24+) device.
3. Tap the downloaded APK to install (enable *Install unknown apps* if prompted).

---

## Overview

**Billuminati** (`com.doctorlestrange.billuminati`) is a fast, private, completely offline Indian GST invoicing studio for native Android. Engineered with calculation parity to the [Billuminati web app](https://github.com/DoctorLestrange/Billuminati), it is built natively with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Room SQLite**, and Android's native **PdfDocument / PdfRenderer / PrintManager** pipeline — with no WebView, no ads, no analytics, and no cloud lock-in.

It preserves Billuminati's **neutral graphite drafting-paper aesthetic** (zero blue tint in Light and Dark themes, subtle `24dp` square drafting grid, and a bundled four-font editorial typography system) inside a mobile-first Android UX tailored for phones, foldables, and tablets.

---

## Key Features

### Accurate Indian GST & Bidirectional Billing Engine
- **Tax Regimes**: Full support for **CGST + SGST** (intra-state), **IGST** (inter-state), and **GST Exempt** invoicing, with automatic per-slab GST breakdown summaries.
- **Bidirectional Reverse Pricing**: Enter any one of **Tax-Exclusive Rate**, **Tax-Inclusive Rate**, **Line Taxable Value**, or **Final Line Total** — dependent fields recalculate with penny-accurate precision, including fractional quantities (e.g., `0.5 kg`) and 25 Indian packaging units.
- **Pre-Tax Discount Calibration**: Per-item and invoice-level discounts are deducted from taxable value **before GST** using tax-factor calibration so entering a ₹ discount reduces the final post-tax total by the exact entered rupee amount while keeping CGST, SGST, and IGST splits compliant.
- **Round-Off & Indian Numbering**: Optional automatic half-up ₹ round-off and Indian numbering-system **Amount in Words** (Lakhs / Crores / Paise).
- **Walk-In & B2B Buyers**: Cash / Counter Sale toggle, whitespace-safe 15-character GSTIN and 11-character IFSC hints, PO reference tracking, and payment status workflows (`Paid`, `Pending`, `Overdue`).

### Mobile-First Android UX & Adaptive Layouts
- **Compact Ledger Overview**: Hero revenue card with tappable `Paid`, `Pending`, and `Overdue` status counters, search/filter/sort sheet, date-range presets/picker, and quick actions (`Edit`, `PDF`, `Duplicate`, `Delete`).
- **3-Tab Phone Invoice Editor**: Focused **`Details` · `Items` · `Totals`** tabs with a sticky bottom Save/Total bar and slide-up **Line Item Editor Sheet**.
- **Tablet & Foldable Adaptive UI**: Upgrades automatically to a side `NavigationRail` and two-pane Invoice Editor with a sticky live Financial Summary (`>= 840dp`).
- **Unsaved-Changes Guard**: Intercepts system Back presses and navigation exits when unsaved edits exist, offering Save & Exit, Discard, or Keep Editing.

### Native `IBM Plex Serif` PDF Studio & Printing
- **Direct Vector PDF Generation**: Uses Android's native `PdfDocument`, `Canvas`, and `StaticLayout` — renders crisp, vector-sharp GST tax invoices in **IBM Plex Serif** with atomic temp-file writes.
- **Collision-Free Pagination**: Pre-measured `StaticLayout` line-item pagination, line-by-line pagination for long notes/terms, wrapped seller/buyer headers, UPI-only or full bank account blocks, and dynamic font-fitting (`drawFittedText`).
- **Customizable Page Studio**: Live multi-page preview with pinch-to-zoom, pan, floating zoom controls, and a slide-up sheet for paper size (`A4`, `Letter`, `Legal`), orientation (`Portrait`, `Landscape`), margin presets (`Compact`, `Standard`, `Wide`), 5 executive accent colors, column visibility toggles, signatory label, and footer note.
- **Native Export & Printing**: Save directly via Android's Storage Access Framework (`CreateDocument`), share through sandboxed `FileProvider`, or print via `PrintManager`.

### Offline-First Storage, Catalog & Portable Backups
- **Local Room SQLite + DataStore**: Invoices, reusable HSN/SKU catalog presets (create, edit, and confirmation-guarded delete), and default seller/bank profiles live locally in Room SQLite; theme and onboarding preferences live in Jetpack DataStore.
- **Cross-Platform JSON Backup & Restore**: Export and import portable JSON backups compatible with Billuminati Web (null-tolerant parsing, partial tax-split recovery, 25 MB safety limit, and atomic transactional **Merge** or confirmation-guarded **Replace All**).
- **Seller Logo Studio**: Choose from **Photos & Gallery** (`PickVisualMedia`) or **Browse Files** (`OpenDocument` / `GetContent` fallback) with automatic scoped media permission retry on `SecurityException`; single-pass EXIF-aware decode normalized to a crisp `512×512` square PNG.

---

## Architecture

Billuminati follows **MVVM + Clean Layer Separation** with unidirectional state flow (`StateFlow` + `collectAsStateWithLifecycle`).

```text
app/src/main/java/com/doctorlestrange/billuminati/
├── MainActivity.kt                  # Edge-to-edge host, adaptive nav (BottomBar / NavigationRail)
├── domain/
│   ├── model/BillingModels.kt       # Moshi-annotated domain models, GST enums, PDF page options
│   └── engine/BillingEngine.kt      # Pure Kotlin GST math, pre-tax discount calibration, INR words, filter & sort
├── data/
│   ├── local/                       # Room database, DAO, entities, and Jetpack DataStore preferences
│   ├── backup/BackupSerializer.kt   # Null- & partial-field-tolerant JSON serializer (Billuminati Web compatible)
│   └── repository/                  # Single source of truth coordinating Room & DataStore
├── service/
│   ├── InvoicePdfGenerator.kt       # Native PdfDocument + StaticLayout vector GST invoice renderer
│   ├── PdfExportHelper.kt           # PdfRenderer rasterization, FileProvider sharing & PrintManager
│   └── LogoProcessor.kt             # Signature-checked, OOM-safe EXIF decode & 512px square PNG encoder
└── ui/
    ├── theme/                       # Neutral graphite ColorScheme & 4 bundled local font families
    ├── viewmodel/                   # Unidirectional UI state, mutex-guarded saves, monotonic invoice numbering
    ├── components/                  # Section cards, focus-safe numeric inputs, date picker, Line Item Editor sheet
    └── screens/                     # Dashboard, Invoice Editor, PDF Preview & Settings, Catalog, Settings
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Kotlin `2.4.21` |
| **UI Framework** | Jetpack Compose (`BOM 2024.09.00`) + Material Design 3 |
| **Navigation** | Navigation Compose `2.8.9` |
| **Local Database** | Room `2.7.0` (SQLite + KSP `2.3.5`) |
| **Preferences** | Jetpack DataStore Preferences `1.1.7` |
| **Serialization** | Moshi `1.15.2` (KSP codegen) |
| **Concurrency** | Kotlin Coroutines & Flow `1.10.2` |
| **PDF & Printing** | Android `PdfDocument`, `PdfRenderer`, `PrintManager`, `FileProvider` |
| **Release Shrinking** | R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) |
| **Testing** | JUnit 4, Robolectric `4.16.1`, Compose UI Test, Coroutines Test |
| **Build System** | Android Gradle Plugin `9.1.1` + Gradle `9.3.1` |

---

## Getting Started

### Prerequisites
- **Android Studio** Ladybug / Meerkat or newer
- **JDK 21** (Java 11 bytecode target)
- **Android SDK 36.1** (`compileSdk = 36` minor 1, `targetSdk = 36`, `minSdk = 24`)

### Clone, Build & Test

```bash
git clone https://github.com/DoctorLestrange/Billuminati-Android.git
cd Billuminati-Android

# Build debug APK (uses your local Android default debug keystore automatically)
gradle :app:assembleDebug

# Run all JVM unit, Room, PDF, and Robolectric Compose UI tests
gradle :app:testDebugUnitTest

# Run Android Lint verification
gradle :app:lintDebug
```

---

## Release Builds & Signing

`app/build.gradle.kts` enables **R8 code shrinking and resource shrinking** for release builds and reads signing credentials exclusively from environment variables — never commit keystores or passwords to version control.

1. Generate an upload keystore:
   ```bash
   keytool -genkeypair -v -keystore billuminati-release.jks -storetype PKCS12 \
     -keyalg RSA -keysize 4096 -validity 10000 -alias upload
   ```
2. Export signing environment variables and build the signed release APK & AAB:
   ```bash
   export KEYSTORE_PATH="/absolute/path/to/billuminati-release.jks"
   export KEY_ALIAS="upload"
   export STORE_PASSWORD="your-store-password"
   export KEY_PASSWORD="your-key-password"

   gradle :app:assembleRelease :app:bundleRelease
   ```

### Automated GitHub Actions Signing Secrets

Add these repository secrets under **Settings -> Secrets and variables -> Actions -> New repository secret**:

| Secret Name | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | Single-line Base64-encoded contents of `billuminati-release.jks` |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password |
| `KEY_ALIAS` | Key alias (defaults to `upload` if omitted) |

When configured, every push to `main` and every `v*` tag automatically builds, signs, checksums (`SHA256SUMS.txt`), and publishes both `.apk` and `.aab` release artifacts under **GitHub Releases**.

---

## Privacy & Permissions

| Capability | Android API Used | Runtime Permission Required |
|---|---|---|
| Logo Selection | **Photos & Gallery** (`PickVisualMedia`), **Browse Files** (`OpenDocument` / `GetContent` fallback) | Scoped media (`READ_MEDIA_IMAGES` / `READ_MEDIA_VISUAL_USER_SELECTED`, or `READ_EXTERNAL_STORAGE` on API ≤ 32) — requested only if needed |
| Save PDF / Export JSON | `ActivityResultContracts.CreateDocument` (SAF) | **None** |
| Import JSON Backup | `ActivityResultContracts.OpenDocument` (SAF) | **None** |
| Share PDF / JSON | `androidx.core.content.FileProvider` (cache sandbox) | **None** |
| Print Invoice | `android.print.PrintManager` | **None** |
| Network / Analytics | None (100% offline) | **None** |

---

## Contributing & Community

- Read [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines and PR checklist.
- Review our [Code of Conduct](CODE_OF_CONDUCT.md).
- Report security issues privately as described in [SECURITY.md](SECURITY.md).
- See [CHANGELOG.md](CHANGELOG.md) for release history.

---

## License

This project is licensed under the **MIT License** — Copyright (c) 2026 **DoctorLestrange**. See [LICENSE](LICENSE).
