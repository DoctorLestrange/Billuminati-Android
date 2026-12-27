<div align="center">

<a href="../../releases/latest">
  <img src="assets/billuminati_logo_banner.svg" alt="Billuminati — Indian GST Billing" width="760" />
</a>

<br />

### Offline-First Indian GST Tax Invoice & Billing Studio for Android

*100% Native Kotlin · Jetpack Compose · Material 3 · Vector IBM Plex Serif PDFs*

<p>
  <a href="../../releases/tag/v0.3.0"><img src="https://img.shields.io/badge/release-v0.3.0-F29B11?style=for-the-badge&logo=github&logoColor=white" alt="Release v0.3.0" /></a>
  <a href="https://developer.android.com"><img src="https://img.shields.io/badge/Android-7.0%2B_(API_24–36)-459B49?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0+" /></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.4.21-18181B?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.4.21" /></a>
  <a href="https://developer.android.com/compose"><img src="https://img.shields.io/badge/Compose-Material_3-18181B?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose Material 3" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-18181B?style=for-the-badge" alt="MIT License" /></a>
</p>

<p>
  <a href="#-download">Download APK</a> •
  <a href="#-features">Features</a> •
  <a href="#-architecture">Architecture</a> •
  <a href="#-build--test">Build & Test</a> •
  <a href="#-privacy--permissions">Privacy</a> •
  <a href="CHANGELOG.md">Changelog</a>
</p>

</div>

---

## ⚡ Why Billuminati?

**Billuminati** (`com.doctorlestrange.billuminati`) is a fast, private, completely offline Indian GST invoicing studio built natively from the ground up with **Kotlin**, **Jetpack Compose**, **Room SQLite**, and Android's native **PdfDocument / PdfRenderer / PrintManager** pipeline.

- **No WebView. No cloud. No ads. No analytics. No `INTERNET` permission.**
- **Calculation parity** with the [Billuminati web app](https://github.com/DoctorLestrange/Billuminati) and cross-platform JSON backup/restore.
- **Drafting-paper aesthetic** — pure neutral graphite Light & Dark themes, GPU-cached `24dp` square grid, and bundled editorial typography (`Plus Jakarta Sans`, `Lora`, `JetBrains Mono`, and `IBM Plex Serif`).

---

## 📥 Download

Signed, **R8-minified** release builds (`.apk` and `.aab`, plus `SHA256SUMS.txt`) are built and published automatically by GitHub Actions on every push to `main` and every `v*` tag.

> **[Download Latest Release — Billuminati v0.3.0](../../releases/latest)**

1. Download **`Billuminati-v0.3.0.apk`** onto any Android 7.0+ (API 24+) device.
2. Tap to install (enable *Install unknown apps* if prompted).
3. *(Optional)* Verify integrity against **`SHA256SUMS.txt`**.

---

## ✨ Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🧮 Indian GST Billing Engine</h3>
      <ul>
        <li><strong>Tax Regimes:</strong> <code>CGST + SGST</code>, <code>IGST</code>, and <code>GST Exempt</code> with per-slab breakdowns.</li>
        <li><strong>Bidirectional Pricing:</strong> Edit Tax-Excl Rate, Tax-Incl Rate, Taxable Value, or Final Line Total — every field updates with penny accuracy.</li>
        <li><strong>Pre-Tax Discounts:</strong> Per-item & invoice-level ₹ discounts calibrated before GST so post-tax totals drop by the exact entered amount.</li>
        <li><strong>INR Formatting:</strong> Half-up round-off, Indian numbering words (Lakhs / Crores / Paise), fractional quantities & 25 packaging units.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>📄 Native Vector PDF Studio</h3>
      <ul>
        <li><strong>Sharp Vector Output:</strong> Native <code>PdfDocument</code> + <code>StaticLayout</code> strictly in <strong>IBM Plex Serif</strong> with atomic temp-file writes.</li>
        <li><strong>Collision-Free Pagination:</strong> Wrapped headers, dynamic font-fitting GST tables, UPI-only or full bank blocks, and line-by-line pagination for long notes/terms.</li>
        <li><strong>Live Preview & Customization:</strong> Pinch-to-zoom preview, <code>A4</code> / <code>Letter</code> / <code>Legal</code>, Portrait / Landscape, 3 margin presets, 5 accent colors, and column toggles.</li>
        <li><strong>Export & Print:</strong> Save via SAF, share via sandboxed <code>FileProvider</code>, or print via <code>PrintManager</code>.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>📱 Fast, Adaptive Android UI</h3>
      <ul>
        <li><strong>Phone-First Editor:</strong> Focused <strong>Details · Items · Totals</strong> tabs with sticky Grand Total/Save bar and slide-up Line Item Editor sheet.</li>
        <li><strong>Tablet & Foldable Ready:</strong> Upgrades automatically to a side <code>NavigationRail</code> and two-pane Editor (<code>≥ 840dp</code>).</li>
        <li><strong>Compact Ledger:</strong> Tappable <code>Paid</code> / <code>Pending</code> / <code>Overdue</code> KPI overview, instant search, date presets, sort sheet & quick actions.</li>
        <li><strong>Built for Speed:</strong> Decoupled <code>StateFlow</code>s, cached Room JSON parsing, GPU-tiled grid shader, O(1) logo cache keys, and smooth loading indicators.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>💾 Offline Storage, Catalog & Backups</h3>
      <ul>
        <li><strong>Local First:</strong> Room SQLite + Jetpack DataStore keep invoices, catalog presets, seller profile & preferences solely on-device.</li>
        <li><strong>Reusable Catalog:</strong> Create, edit, and confirmation-guarded delete HSN/SKU presets for 1-tap invoice entry.</li>
        <li><strong>Cross-Platform JSON Backup:</strong> Null-tolerant & partial-tax-split-safe import/export compatible with Billuminati Web (<code>Merge</code> or guarded <code>Replace All</code>).</li>
        <li><strong>Logo Studio:</strong> Pick from <strong>Photos & Gallery</strong> or <strong>Browse Files</strong>; single-pass EXIF-aware decode normalized to <code>512×512</code> PNG.</li>
      </ul>
    </td>
  </tr>
</table>

---

## 🏗 Architecture

MVVM with clean layer separation and unidirectional state flow (`StateFlow` + `collectAsStateWithLifecycle`):

```text
app/src/main/java/com/doctorlestrange/billuminati/
├── MainActivity.kt                  # Edge-to-edge host, adaptive nav, GPU-cached grid layer
├── domain/
│   ├── model/BillingModels.kt       # Moshi models, GST enums, packaging units, PDF options
│   └── engine/BillingEngine.kt      # Pure Kotlin GST math, pre-tax discounts, INR words, filter/sort
├── data/
│   ├── local/                       # Room database, DAO, entities & DataStore preferences
│   ├── backup/BackupSerializer.kt   # Null- & partial-field-tolerant JSON backup engine
│   └── repository/                  # Cached invoice parsing & single source of truth
├── service/
│   ├── InvoicePdfGenerator.kt       # Atomic native PdfDocument + StaticLayout renderer
│   ├── PdfExportHelper.kt           # PdfRenderer rasterizer, FileProvider sharing & PrintManager
│   └── LogoProcessor.kt             # Single-pass EXIF-safe decode & 512×512 square PNG encoder
└── ui/
    ├── theme/                       # Neutral graphite ColorScheme, tiled grid shader & 4 local fonts
    ├── viewmodel/                   # Decoupled StateFlows, mutex-guarded saves & invoice numbering
    ├── components/                  # Loading screen, logo picker, focus-safe inputs & Line Item sheet
    └── screens/                     # Dashboard, Editor, PDF Preview/Settings, Catalog & Settings
```

---

## 🛠 Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Kotlin `2.4.21` (Java 11 bytecode) |
| **UI** | Jetpack Compose (`BOM 2024.09.00`) · Material Design 3 |
| **Navigation** | Navigation Compose `2.8.9` |
| **Persistence** | Room `2.7.0` (SQLite + KSP `2.3.5`) · DataStore Preferences `1.1.7` |
| **Serialization** | Moshi `1.15.2` (KSP codegen) |
| **Async** | Kotlin Coroutines & Flow `1.10.2` |
| **PDF / Print** | Android `PdfDocument`, `PdfRenderer`, `PrintManager`, `FileProvider` |
| **Optimization** | R8 code & resource shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`) |
| **Testing** | JUnit 4 · Robolectric `4.16.1` · Compose UI Test · Coroutines Test |
| **Build** | Android Gradle Plugin `9.1.1` · Gradle `9.3.1` |

---

## 🚀 Build & Test

### Prerequisites
- **Android Studio** Ladybug / Meerkat or newer
- **JDK 21**
- **Android SDK 36.1** (`compileSdk = 36` minor 1, `targetSdk = 36`, `minSdk = 24`)

```bash
git clone https://github.com/DoctorLestrange/Billuminati-Android.git
cd Billuminati-Android

# Debug APK (uses default Android debug keystore automatically)
gradle :app:assembleDebug

# Unit, Room, PDF & Robolectric Compose UI tests
gradle :app:testDebugUnitTest

# Android Lint
gradle :app:lintDebug
```

### Signed Release Builds & CI

Release builds enable R8 shrinking and read signing credentials strictly from environment variables:

```bash
export KEYSTORE_PATH="/absolute/path/to/billuminati-release.jks"
export KEY_ALIAS="upload"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"

gradle :app:assembleRelease :app:bundleRelease
```

For automated GitHub Releases, configure these secrets under **Settings → Secrets and variables → Actions**:

| Secret | Purpose |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | Single-line Base64 contents of your `.jks` keystore |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password |
| `KEY_ALIAS` | Key alias (defaults to `upload`) |

CI decodes the keystore strictly into `$RUNNER_TEMP`, verifies it with `keytool -storepass:env` and `apksigner`, publishes **`Billuminati-v<version>.apk`**, **`Billuminati-v<version>.aab`**, and **`SHA256SUMS.txt`**, and cleans up the temporary keystore afterward.

---

## 🔒 Privacy & Permissions

| Capability | Android API Used | Permission |
|---|---|---|
| Logo Selection | **Photos & Gallery** (`PickVisualMedia`), **Browse Files** (`OpenDocument` / `GetContent`) | Scoped read-only media (`READ_MEDIA_IMAGES` / `READ_MEDIA_VISUAL_USER_SELECTED`, or `READ_EXTERNAL_STORAGE` on API ≤ 32) — requested only if needed |
| Save PDF / Export JSON | `CreateDocument` (SAF) | **None** |
| Import JSON Backup | `OpenDocument` (SAF) | **None** |
| Share PDF / JSON | Sandboxed `FileProvider` | **None** |
| Print Invoice | `PrintManager` | **None** |
| Network / Telemetry | None (100% offline) | **None** (`INTERNET` not declared) |

---

## 🤝 Contributing & License

- [CONTRIBUTING.md](CONTRIBUTING.md) · [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) · [SECURITY.md](SECURITY.md) · [CHANGELOG.md](CHANGELOG.md)
- Licensed under the **MIT License** — Copyright © 2026 **[DoctorLestrange](https://github.com/DoctorLestrange)**. See [LICENSE](LICENSE).
