# Technical Details & Integration Walkthrough

Detailed architecture, SDK call reference, testing guide, troubleshooting, and platform notes for the QuickBite Playtime Studio demo.

---

## Try it in Android Studio

1. Clone the repository:
   ```bash
   git clone https://github.com/OphyBoamah/adjoe-playtime-delivery-demo.git
   cd adjoe-playtime-delivery-demo
   ```
2. Open the project in Android Studio (JDK 17 required) and let Gradle sync.
3. Create or select an AVD using a **Google Play** system image (e.g., `google_apis_playstore`, API 34) — Google Play Services is required for the Advertising ID.
4. Run the `app` configuration.
5. Enable verbose adjoe SDK logging on your device or emulator:
   ```bash
   adb shell setprop debug.adjoe.logging true
   ```

---

## How the integration works

1. **Initialize the SDK in `Application.onCreate`** — `QuickBiteApp` generates or loads a stable, non-PII UUID v4 from `SharedPreferences` ([UserIdStore.kt](../app/src/main/java/com/adjoetest/app/user/UserIdStore.kt#L22-L31)) and calls `Playtime.initPlaytime` with `InitOptions(sdkHash, userId)` ([QuickBiteApp.kt](../app/src/main/java/com/adjoetest/app/QuickBiteApp.kt#L18-L49)).
2. **Collect explicit TOS consent** — Before any campaign request is made, the UI renders an inline consent card with an adjoe Terms link ([OrderTrackingScreen.kt](../app/src/main/java/com/adjoetest/app/ui/OrderTrackingScreen.kt#L442-L501)). Tapping **I agree** calls `PlaytimeStudio.updateTosConsent(TosConsentAction.ACCEPT)` ([OrderTrackingViewModel.kt](../app/src/main/java/com/adjoetest/app/ui/OrderTrackingViewModel.kt#L145-L167), [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L84-L123)).
3. **Check SDK readiness (`campaignsAvailable`)** — After initialization and consent, `OrderTrackingViewModel.refreshContent` inspects `Playtime.getStatus()` ([AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L63-L82)) and gates campaign fetching on `details.campaignsAvailable` while treating `isFraud` as informational only ([OrderTrackingViewModel.kt](../app/src/main/java/com/adjoetest/app/ui/OrderTrackingViewModel.kt#L262-L313)).
4. **Fetch campaigns for the carousel** — Calls `PlaytimeStudio.getCampaigns` with `StudioPlacement.OrderPage`, `AppCategory.GAMING`, and `DisplayFormat.Carousel`, caches the exact SDK `PlaytimeCampaign` objects verbatim by opaque ID, preserves SDK ordering, and formats reward labels directly from SDK-provided totals ([AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L159-L205), [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L394-L422), [CampaignMapper.kt](../app/src/main/java/com/adjoetest/app/playtime/CampaignMapper.kt#L34-L73)).
5. **Report `DEFAULT` impressions on full visibility** — Each `CampaignCard` uses a custom `Modifier.onFullyVisible` check verifying unclipped window bounds ([VisibilityTracking.kt](../app/src/main/java/com/adjoetest/app/ui/VisibilityTracking.kt#L19-L51), [OrderTrackingScreen.kt](../app/src/main/java/com/adjoetest/app/ui/OrderTrackingScreen.kt#L683-L689)). The ViewModel deduplicates per visit and invokes `PlaytimeStudio.executeCampaignImpression(campaign, PlaytimeImpressionType.DEFAULT)` ([OrderTrackingViewModel.kt](../app/src/main/java/com/adjoetest/app/ui/OrderTrackingViewModel.kt#L196-L202), [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L251-L303)).
6. **Open campaign details (auto-tracks `ENGAGED`)** — Tapping a card calls `PlaytimeStudio.showCampaignDetails(activity, campaign)` without retaining an `Activity` reference; the SDK automatically records an `ENGAGED` impression ([OrderTrackingViewModel.kt](../app/src/main/java/com/adjoetest/app/ui/OrderTrackingViewModel.kt#L204-L213), [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L305-L350)).
7. **Track and launch installed games** — `PlaytimeStudio.getInstalledCampaigns` populates the **Your games** section with `PENDING`, `INSTALLED`, or `FAILED` states and polls while installs are `PENDING`; tapping **Play now** calls `PlaytimeStudio.openInstalledCampaign` ([AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L207-L249), [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L352-L392), [CampaignMapper.kt](../app/src/main/java/com/adjoetest/app/playtime/CampaignMapper.kt#L75-L112), [OrderTrackingViewModel.kt](../app/src/main/java/com/adjoetest/app/ui/OrderTrackingViewModel.kt#L215-L223), [OrderTrackingViewModel.kt](../app/src/main/java/com/adjoetest/app/ui/OrderTrackingViewModel.kt#L369-L395)).
8. **Credit the wallet via backend S2S payouts** — The header's `Credits: 120` chip is a local placeholder ([OrderTrackingScreen.kt](../app/src/main/java/com/adjoetest/app/ui/OrderTrackingScreen.kt#L242-L257)). In production, your backend receives adjoe server-to-server (S2S) payout callbacks keyed by the same `user_uuid` passed during `initPlaytime` ([UserIdStore.kt](../app/src/main/java/com/adjoetest/app/user/UserIdStore.kt#L11-L14)) and credits the user's wallet.

---

## SDK calls used

| SDK Method | File | Why |
| :--- | :--- | :--- |
| `Playtime.initPlaytime` | [QuickBiteApp.kt](../app/src/main/java/com/adjoetest/app/QuickBiteApp.kt#L33-L45) | Initialize Playtime SDK once at app startup with `sdkHash` and persistent `userId`. |
| `Playtime.getStatus` | [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L65-L77) | Read init state, TOS/usage flags, `campaignsAvailable`, and `campaignsState`. |
| `PlaytimeStudio.updateTosConsent` | [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L95-L114) | Record explicit user acceptance or withdrawal of adjoe Terms of Service. |
| `PlaytimeStudio.showPermissionsPrompt` | [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L129-L148) | Optionally request Android usage access for time-based reward campaigns. |
| `PlaytimeStudio.getCampaigns` | [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L168-L196) | Fetch available gaming campaigns for `StudioPlacement.OrderPage` / `DisplayFormat.Carousel`. |
| `PlaytimeStudio.executeCampaignImpression` | [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L258-L293) | Report a `DEFAULT` impression once a campaign card is fully visible on screen. |
| `PlaytimeStudio.showCampaignDetails` | [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L316-L340) | Open adjoe's native campaign detail screen (automatically tracks an `ENGAGED` impression). |
| `PlaytimeStudio.getInstalledCampaigns` | [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L212-L240) | Load previously installed/pending campaigns for the **Your games** section. |
| `PlaytimeStudio.openInstalledCampaign` | [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L359-L382) | Launch an installed campaign directly when the user taps **Play now**. |

---

## Testing

### Automated tests
- **Unit tests** (order timer, reward/status mapping, ViewModel state transitions, retry/dedup/polling logic):
  ```bash
  ./gradlew testDebugUnitTest
  ```
- **Screenshot tests (Roborazzi)** — Verifies all 8 UI states rendered on JVM with sample data against committed baselines under `docs/screenshots/`:
  ```bash
  ./gradlew verifyRoborazziDebug
  ```
  To update baselines after intentional UI changes:
  ```bash
  ./gradlew recordRoborazziDebug
  ```
- **Emulator smoke run** — [.github/workflows/emulator.yml](../.github/workflows/emulator.yml) boots an API 34 Google Play emulator, enables `debug.adjoe.logging`, installs the debug APK, taps **I agree**, records `smoke-video.mp4` and screenshots, captures logcat, and fails on any fatal exception in `com.adjoetest.app`.

### Manual test checklist (M1–M7)
- [ ] **M1 — First launch:** Order card and consent card are visible; no campaign requests appear in the Developer Status panel log yet.
- [ ] **M2 — Tap "I agree":** `updateTosConsent` succeeds; the carousel loads campaigns (or the Developer Status panel shows why none are returned).
- [ ] **M3 — Scroll a card fully into view:** One `DEFAULT` impression is logged for that campaign; scrolling away and back does not log a duplicate for the same visit.
- [ ] **M4 — Tap a card:** adjoe's campaign detail page opens; install the game and return to QuickBite; the game appears under **Your games** as pending (`Verifying install…`), then installed.
- [ ] **M5 — Launch installed game:** Tapping **Play now** opens the installed game.
- [ ] **M6 — Order reaches Delivered:** When the countdown hits `Delivered`, the discovery carousel collapses while **Your games** remains visible.
- [ ] **M7 — VPN enabled:** The screen displays the friendly VPN banner (`Turn off your VPN to see games`) and the Developer Status panel reports `VPN_DETECTED`.

---

## Troubleshooting

### Why is the carousel empty?
Open the **Developer Status** panel by **long-pressing the `QuickBite` header** ([OrderTrackingScreen.kt](../app/src/main/java/com/adjoetest/app/ui/OrderTrackingScreen.kt#L307-L318), [StatusPanel.kt](../app/src/main/java/com/adjoetest/app/ui/StatusPanel.kt#L64-L175)) and check `details.campaignsAvailable` and `details.campaignsState`:

- `READY` — Campaigns are eligible to be fetched; an empty list usually means no live offers match the current device/country/sandbox configuration.
- `BLOCKED` — The device or account is currently blocked from receiving campaigns.
- `VPN_DETECTED` — A VPN or proxy is active; disable it and tap **Refresh campaigns**.
- `GEO_MISMATCH` — The device's IP location does not match the expected store/device region.
- `NOT_INITIALIZED` — `Playtime.initPlaytime` has not completed or failed.

Other common causes:
- **Emulators & data-center IPs:** Emulators and CI/cloud runners often receive empty campaign lists unless the device's Advertising ID is registered as a test device in the adjoe dashboard.
- **Sandbox / Studio configuration:** Verify that the SDK hash has Playtime Studio enabled (and sandbox mode configured if testing with test offers).

### Where to inspect SDK error codes
Long-press **QuickBite** in the top bar to open the **Developer Status** sheet ([StatusPanel.kt](../app/src/main/java/com/adjoetest/app/ui/StatusPanel.kt#L148-L234)). Every failed SDK call logs its `code`, `errorType`, `isRetryable`, and `message` both in the sheet's **Last 20 SDK calls** section and in Logcat under the `AdjoePlaytimeGateway` tag.

---

## Notes on the adjoe docs

The adjoe Android error-handling documentation references `PlaytimeException.ErrorType.NETWORK`. In Playtime SDK `5.1.6`, the actual Kotlin enum is top-level `io.adjoe.sdk.PlaytimeErrorType` (see [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L10) and [AdjoePlaytimeGateway.kt](../app/src/main/java/com/adjoetest/app/playtime/AdjoePlaytimeGateway.kt#L477-L485)).

---

## iOS notes

An equivalent iOS implementation follows the same Quick-Start Custom UI flow using the iOS Playtime Studio SDK:
- **App Attest** is required on iOS.
- **Time-based campaigns** (usage-access playtime rewards) are Android-only.
- The bundle ID `io.adjoe.MonetizeTestApp` and the iOS SDK hash belong to adjoe's test setup.

---

## Project structure & CI/CD

```text
.
├── .github/
│   ├── scripts/emulator-smoke.sh
│   └── workflows/
│       ├── ci.yml                 # Lint, unit tests, Roborazzi verification, debug APK build
│       ├── emulator.yml           # API 34 Google Play emulator smoke run + video/logcat artifacts
│       └── release.yml            # Builds and publishes versioned debug-signed APK on v* tags
├── docs/
│   ├── INTEGRATION_GUIDE.md       # 1-page developer guide
│   ├── WHY_DELIVERY.md            # Use-case rationale
│   ├── TECHNICAL_DETAILS.md       # Full walkthrough, SDK table, testing & troubleshooting
│   └── screenshots/               # Committed Roborazzi JVM baselines (sample data)
└── app/src/
    ├── main/java/com/adjoetest/app/
    │   ├── QuickBiteApp.kt        # Application.onCreate + Playtime.initPlaytime
    │   ├── MainActivity.kt        # Compose host
    │   ├── order/                 # OrderSimulator (25-min countdown, 4 stages)
    │   ├── playtime/              # PlaytimeGateway, AdjoePlaytimeGateway, CampaignMapper, models
    │   ├── ui/                    # OrderTrackingScreen, ViewModel, VisibilityTracking, StatusPanel
    │   └── user/                  # UserIdStore (persistent UUID v4)
    └── test/java/com/adjoetest/app/
        ├── order/                 # OrderSimulatorTest
        ├── playtime/              # CampaignMapperTest, FakePlaytimeGateway
        └── ui/                    # OrderTrackingViewModelTest, OrderTrackingScreenshotTest
```

- **`ci.yml`** — Runs `./gradlew lintDebug testDebugUnitTest verifyRoborazziDebug assembleDebug` on pushes and PRs to `main`, uploading the debug APK, test/lint reports, and Roborazzi outputs.
- **`emulator.yml`** — Runs on pushes to `main` and manual `workflow_dispatch`; boots an API 34 `google_apis_playstore` emulator, exercises launch and consent, and uploads `smoke-video.mp4`, `screens/*.png`, `logcat.txt`, and `logcat-adjoe.txt`.
- **`release.yml`** — Triggered by `v*` tags (or manual dispatch); builds `quickbite-playtime-demo-<version>.apk` and attaches it to a GitHub Release.

---

## Security notes

- `ADJOE_SDK_HASH` is a **public client-side application identifier** compiled into every APK (similar to an analytics app ID) and is not a secret.
- **Server-to-server (S2S) payout signing secrets and Offer API keys** are confidential credentials that must live strictly on your backend and never appear in client code or this repository.
