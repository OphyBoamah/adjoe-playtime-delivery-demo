# Integrating adjoe Playtime into a Food-Delivery App

A quick guide for Android teams adding an "Earn While You Wait" game carousel to an order-tracking experience.

## Why Playtime Fits Delivery

- **20–40 minutes of idle wait time:** Customers have time to kill between checkout and the doorbell.
- **Most-viewed screen:** Order tracking gets repeated check-ins, giving offers high organic visibility.
- **Lower fee friction, higher retention:** Earned credits offset delivery fees and nudge users toward their next order.
- **Incremental revenue:** Monetizes dead space on an otherwise static screen without adding intrusive ads.

## How to Integrate

1. **Add the dependency.** Register the adjoe Maven repository (`https://releases.adjoe.io/maven`) and add `io.adjoe:adjoe-sdk-android:5.1.6` to your app module.
2. **Initialize at startup.** Call `Playtime.initPlaytime(...)` in `Application.onCreate` using a stable, non-PII customer ID that matches the `user_uuid` your backend expects for payouts.
3. **Collect explicit consent.** Present a clear opt-in before loading offers and record acceptance with `PlaytimeStudio.updateTosConsent(TosConsentAction.ACCEPT, ...)`.
4. **Gate the UI on availability.** Check `Playtime.getStatus().details.campaignsAvailable` before rendering the section.
5. **Fetch offers for the order screen.** Request campaigns with `StudioPlacement.OrderPage` and `DisplayFormat.Carousel`.
6. **Track impressions and handle taps.** Fire a `DEFAULT` impression once a card is fully visible. On tap, call `PlaytimeStudio.showCampaignDetails(...)`—it tracks the `ENGAGED` event automatically.
7. **Surface installed games.** Load active installs via `getInstalledCampaigns` and launch them directly with `openInstalledCampaign`.
8. **Credit wallets server-side.** Implement adjoe's server-to-server (S2S) payout endpoint on your backend to verify callbacks and credit the user's delivery wallet.

## Where It Lives in the UX

- **Active order:** Render the carousel directly below the order status card.
- **On delivery:** Collapse the carousel automatically so rating, tipping, and support take focus.
- **Ongoing access:** Keep a **"Your games"** section accessible, with an optional entry point from your Wallet or Rewards tab.

## Do and Don't

- **Do not** block or delay live order status, ETA, or courier updates while the SDK loads.
- **Never** auto-accept Terms of Service consent on the user's behalf.
- **Never** alter displayed reward values or recompute them from `boostFactor`—render SDK values as provided.
- **Do** collapse the discovery carousel as soon as the order is marked delivered.

## Using an AI Coding Agent?

Point your coding agent at adjoe's **Playtime AI Toolkit** so it generates accurate SDK method signatures and placement enums. Keep secrets—such as your S2S payout token and Offer API key—out of prompts and client-side code.
