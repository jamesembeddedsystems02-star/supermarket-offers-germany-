# Supermarket Offers Germany — Angebote & Prospekte Android App

German supermarket offers and weekly flyers in one Android app: PLZ-based source links, Aldi, Lidl, REWE and more, favorites, shopping lists and weekly reminders.

**Deutsch:** Supermarkt-Angebote und Wochenprospekte nach Postleitzahl (PLZ) finden, Lieblingsmärkte speichern und eine Einkaufsliste verwalten. Die Angebote werden auf den offiziellen Webseiten der Anbieter geöffnet.

## What it does

- Set your German postal code (PLZ), or tap **Use my location** to fill it in.
- Shows today's date and where the weekly offer cycle is (new flyers usually start Monday).
- One tap opens the live offers of 32 sources, grouped and searchable:
  - **Flyer portals** (every store for your area): kaufDA, Marktguru, MeinProspekt, Discounto
  - **Discounters**: Aldi Nord, Aldi Süd, Lidl, Netto Marken-Discount, Penny, Norma
  - **Supermarkets**: REWE, EDEKA, nahkauf
  - **Hypermarkets**: Kaufland, Globus, Marktkauf, famila Nordost, famila Nordwest
  - **Regional**: HIT, tegut, Combi, Jibi, Konsum Leipzig, Simmel, Feneberg, V-Markt, AEZ
  - **Organic**: Alnatura, denn's Biomarkt, Bio Company
  - **International**: Mix Markt
- Search box filters by store name or region.
- Offers open in your browser (as an in-app browser tab where supported). Your PLZ is copied to the clipboard so you can paste it when a site asks.
- **Favourite stores**: tap ☆ (or long-press a store) to pin it to the top.
- **Shopping list**: add items, tick them off in the store, share the list.
- **Monday reminder** (menu): a notification when the new weekly offers start.
- **Stores on map** shows supermarkets around your PLZ in your maps app.
- English and German UI (follows the phone language).

Offers are always shown live from each publisher's own website. The app does not copy, store or redistribute any offer data.

## Download the APK

- **Latest release:** see [Releases](../../releases) and download `SupermarketOffersGermany.apk`.
- **Latest build from `main`:** open the [Actions](../../actions) tab, pick the newest *Build APK* run and download the `SupermarketOffersGermany-apk` artifact.

On the phone, allow "Install unknown apps" for your browser or file manager, then open the APK.

> The APK is signed with a CI debug key, which changes between builds. If an update refuses to install, uninstall the old version first. Use your own keystore before publishing on Google Play.

## Development

```bash
./gradlew :app:testDebugUnitTest   # JVM unit tests (app/src/test)
./gradlew :app:lintRelease           # Android lint (fails on errors)
./gradlew :app:assembleRelease :app:bundleRelease
```

- Pure logic (postal-code validation, reminder schedule, shopping-list storage, store filtering) lives in `Logic.kt` and is unit-tested.
- Release builds are shrunk and obfuscated with R8. CI uploads `mapping.txt` (artifact `r8-mapping`) – add it to each Play Console release so crash reports are readable.
- CI runs lint and tests before building and publishing; Dependabot opens weekly update PRs for Gradle and Actions.
- No third-party runtime libraries: the app uses only the Android framework.

## Build locally

Requirements: JDK 17 and the Android SDK (Android Studio installs both).

```bash
./gradlew :app:assembleRelease
# -> app/build/outputs/apk/release/app-release.apk
```

## Project layout

| Path | Purpose |
|---|---|
| `app/src/main/java/.../Sources.kt` | List of offer sources and their URLs — edit here to add or change one |
| `app/src/main/java/.../MainActivity.kt` | Home screen: PLZ, location, source list |
| `app/src/main/java/.../Browser.kt` | Opens a source in the user's browser / Custom Tab |
| `app/src/main/java/.../ShoppingListActivity.kt` | Shopping list |
| `app/src/main/java/.../Reminder.kt` | Monday reminder notification |
| `.github/workflows/build-apk.yml` | Builds the APK on every push; publishes a release for `v*` tags |

## Release a new version

Bump `versionCode` / `versionName` in `app/build.gradle.kts` and push to `main`. The build job publishes (or updates) the release `v<versionName>` with the APK attached. Pushing a `v*` tag works too.

## Google Play

Everything for the Play Store lives in [`play-store/`](play-store/): the step-by-step [publishing checklist](play-store/PUBLISHING.md), German and English listing texts, Data safety and content-rating answers, and the icon and feature graphic. Privacy policy: [`docs/privacy-policy.md`](docs/privacy-policy.md).

## Roadmap ideas

- Real offer search across chains via a licensed data partner or affiliate feed
