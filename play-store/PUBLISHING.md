# Publishing on Google Play – checklist

What's already done in this repo is marked ✅. The rest needs you (accounts, secrets, phone screenshots).

## 1. App build ✅
- Targets **Android 16 (API 36)** – required for new apps since 31 Aug 2026.
- Predictive back and edge-to-edge handled for Android 16.
- CI builds a signed **app bundle (`.aab`)** – the format Play requires – as the artifact `SupermarketOffersGermany-aab-for-google-play`.
- `versionCode` = CI run number, so every upload is higher than the last.

## 2. Create your upload key (once, on your PC)

Needs a JDK (Android Studio includes one). **Keep the `.jks` file and passwords safe and private – never commit them.**

```bash
keytool -genkeypair -v -keystore upload.jks -alias upload \
  -keyalg RSA -keysize 4096 -validity 10000
# Linux/macOS:
base64 -w0 upload.jks > upload.jks.b64      # macOS: base64 -i upload.jks -o upload.jks.b64
# Windows PowerShell:
[Convert]::ToBase64String([IO.File]::ReadAllBytes("upload.jks")) > upload.jks.b64
```

## 3. Add the key to GitHub (Settings → Secrets and variables → Actions → New repository secret)

| Secret | Value |
|---|---|
| `UPLOAD_KEYSTORE_BASE64` | contents of `upload.jks.b64` |
| `UPLOAD_KEYSTORE_PASSWORD` | keystore password |
| `UPLOAD_KEY_ALIAS` | `upload` |
| `UPLOAD_KEY_PASSWORD` | key password (same as keystore password if you pressed Enter) |

Then re-run the *Build APK* workflow (Actions → Build APK → Run workflow). The log says "Upload key found" and the `.aab` is now upload-signed.

> Use **Play App Signing** (default in Play Console). Google holds the real app-signing key; if you ever lose the upload key, you can ask Google to reset it.

## 4. Play Console account
- Register at <https://play.google.com/console> (one-time US$25 fee, identity verification).
- **New personal accounts must run a closed test with at least 12 testers, opted in continuously for 14 days, before production.** Recruit 15–20 testers to allow for drop-outs. Organisation accounts (need a D-U-N-S number) are exempt.

## 5. Create the app in Play Console
- App name: see `listing-de.md` · Default language: **German (de-DE)**, add English translation from `listing-en.md`
- App or game: **App** · Free
- Countries: **Germany** (add Austria later only if you add Austrian chains)

## 6. Store listing
| Asset | File / status |
|---|---|
| App icon 512×512 | ✅ `graphics/icon-512.png` |
| Feature graphic 1024×500 | ✅ `graphics/feature-graphic-1024x500.png` |
| Phone screenshots (min 2, ideally 4–8) | ❌ take on your phone: home screen with a PLZ set, a flyer portal open, a chain's offers, the map |
| Texts | ✅ `listing-de.md`, `listing-en.md` |
| Contact email | ❌ required, shown publicly |

## 7. App content forms
All answers prepared in ✅ `data-safety-and-rating.md` (privacy policy URL, data safety, ads, content rating, target audience).

## 8. Release
1. **Testing → Closed testing** → create track → upload the `.aab` → add tester emails → share the opt-in link.
2. Wait 14 days with ≥12 testers opted in; fix feedback (push to `main` → new `.aab`).
3. With every release, upload the matching `mapping.txt` (CI artifact `r8-mapping`) under *App bundle explorer → Downloads → ReTrace mapping file*.
4. **Apply for production access**, answer the questionnaire, then promote the release to Production.

## Webview policy ✅ (addressed in v0.4)
Google Play rejects apps whose main purpose is showing other companies' websites inside a WebView without permission. Since v0.4 the app:
- **does not embed any third-party website** – stores open in the user's own browser (Custom Tab where supported);
- has **its own core features**: favourite stores, shopping list with sharing, Monday offers reminder, store finder on the map, searchable directory of 30+ chains.

Remaining tips for review:
- Keep retailer names and logos **out of the app title, icon and screenshot captions** (the listing texts already do).
- Screenshots should show the app's own screens: store directory with favourites, shopping list, reminder menu.
- If a reviewer still flags it, reply that the app is a store directory + shopping list and links out to official sites, and consider adding a licensed offers feed later.
