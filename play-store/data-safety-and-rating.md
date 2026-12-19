# Play Console forms – suggested answers

Check each answer against the app as it is when you submit; update this file if the app changes.

## App content → Privacy policy
URL: `https://github.com/jamesembeddedsystems02-star/supermarket-offers-germany-/blob/main/docs/privacy-policy.md`

## App content → Data safety

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **Yes** (approximate location, see below) |
| Is all user data encrypted in transit? | **Yes** (HTTPS) |
| Do you provide a way for users to request that their data is deleted? | **Yes** – clear app storage / uninstall; nothing is held server-side |

**Location → Approximate location**
- Collected: **Yes** · Shared: **No**
- Processed ephemerally: **Yes**
- Required or optional: **Optional** (users can type a postal code instead)
- Purpose: **App functionality**

All other data types (personal info, financial, messages, photos, files, contacts, app activity, device IDs, etc.): **Not collected**.

> Why declare location at all: Android's Geocoder may send coordinates to Google to look up the postal code. Declaring it as optional + ephemeral is the conservative, accurate choice.

## App content → Ads
**No, my app does not contain ads.**

## App content → App access
**All functionality is available without special access** (no login).

## App content → Target audience
**18 and over** (or 13+). Do not select children's age groups.

## App content → Content rating (IARC questionnaire)
- Category: **Reference, News, or Educational** → if offered, otherwise **All other app types**
- Violence, sexuality, language, controlled substances, gambling: **No**
- User interaction / user-generated content: **No**
- Shares user location with other users: **No**
- **Allows users to purchase digital goods: No**
- **Unrestricted internet access / web browsing: No** – websites open in the user's own browser, not inside the app

Expected result: rated for all ages (USK 0 / PEGI 3), possibly with an "unrestricted internet" note.

## App content → Government apps / Financial features / Health
**No** to all.
