# QuickBite — adjoe Playtime Studio Android Demo

[![CI](https://github.com/OphyBoamah/adjoe-playtime-delivery-demo/actions/workflows/ci.yml/badge.svg)](https://github.com/OphyBoamah/adjoe-playtime-delivery-demo/actions/workflows/ci.yml)

A minimal Jetpack Compose food-delivery order-tracking app demonstrating a live **adjoe Playtime Studio (Quick-Start Custom UI)** integration on Android (`io.adjoe:adjoe-sdk-android:5.1.6`).

**[Download Latest Release APK (`quickbite-playtime-demo-v1.0.0.apk`)](https://github.com/OphyBoamah/adjoe-playtime-delivery-demo/releases/latest)** — debug-signed for direct install on Android devices without an IDE.

---

## What it does

While a customer waits 25 minutes for their food delivery, an **Earn while you wait** carousel (`StudioPlacement.OrderPage`, `DisplayFormat.Carousel`) lets them discover partner games and earn delivery credits. Once the order arrives, the carousel collapses while **Your games** stays visible so they can keep playing installed titles.

### Live Demo

<p align="center">
  <img src="docs/screenshots/demo.gif" alt="Live QuickBite adjoe Playtime Studio demo" width="280" />
</p>

### UI States (Roborazzi test renders)

> The static screenshots below are Roborazzi JVM test renders using sample data. The shipped APK runs live adjoe SDK calls only with no fake campaign data.

| First launch & consent | Loading skeletons | Promoted campaign carousel | Your games states |
| :---: | :---: | :---: | :---: |
| ![First launch consent](docs/screenshots/01_first_launch_consent.png) | ![Loading skeletons](docs/screenshots/02_loading_skeletons.png) | ![Carousel promoted](docs/screenshots/03_carousel_promoted.png) | ![Your games states](docs/screenshots/04_your_games_states.png) |

| Order delivered | Empty carousel | VPN detected | Developer Status panel |
| :---: | :---: | :---: | :---: |
| ![Delivered state](docs/screenshots/05_delivered_state.png) | ![Empty state](docs/screenshots/06_empty_state.png) | ![VPN state](docs/screenshots/07_vpn_state.png) | ![Status panel](docs/screenshots/08_status_panel.png) |

---

## Quick start

- **Android phone (no IDE):** Download `quickbite-playtime-demo-v1.0.0.apk` from [Releases](https://github.com/OphyBoamah/adjoe-playtime-delivery-demo/releases/latest), allow installs from this source, and open **QuickBite**. Long-press the **QuickBite** header at any time to open the live **Developer Status** panel.
- **No phone?** Open the **Actions** tab → latest **Emulator Smoke Test** run → download `emulator-smoke-artifacts` (`smoke-video.mp4`, screenshots, and `logcat-adjoe.txt`), or upload the APK to [Appetize.io](https://appetize.io/).
- **Android Studio:** Clone, open with JDK 17, and run on a **Google Play** AVD (API 34). See [setup steps](docs/TECHNICAL_DETAILS.md#try-it-in-android-studio).

---

## Documentation

- **[Integration Guide (1-page)](docs/INTEGRATION_GUIDE.md)** — Why Playtime fits delivery, 8-step integration checklist, UX placement, and guardrails.
- **[Why Food Delivery](docs/WHY_DELIVERY.md)** — Short note on why this vertical was chosen.
- **[Technical Details](docs/TECHNICAL_DETAILS.md)** — Full reference for reviewers:
  - [How the integration works (file & line links)](docs/TECHNICAL_DETAILS.md#how-the-integration-works)
  - [SDK calls used](docs/TECHNICAL_DETAILS.md#sdk-calls-used)
  - [Automated tests & manual test checklist (M1–M7)](docs/TECHNICAL_DETAILS.md#testing)
  - [Troubleshooting & empty carousel](docs/TECHNICAL_DETAILS.md#troubleshooting)
  - [Notes on the adjoe docs & iOS notes](docs/TECHNICAL_DETAILS.md#notes-on-the-adjoe-docs)
  - [Project structure, CI/CD & security notes](docs/TECHNICAL_DETAILS.md#project-structure--cicd)
