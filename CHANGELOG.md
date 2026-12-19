# Changelog

## 1.1.0 – 2026-12-19
Fixes from code review:
- Reminder stays at Monday 08:00 across daylight-saving changes (self re-arming one-shot alarm) and is re-armed after clock or time-zone changes.
- Reminder only turns on after notifications are allowed; warns if notifications are blocked in system settings; menu tick always matches.
- Shopping list asks before deleting an item.
- A postal code typed but not saved is used when opening a store; keyboard "Done" saves it.
- No double "copied" message on Android 13+.
- Favourites keyed by a stable store id, so renaming a store keeps them.

Improvements:
- Dark mode (follows system).
- Shopping list moved to the action bar; larger disclaimer text; section headers marked as headings for screen readers.

## 1.0.0 – 2026-12-19
- Production hardening: R8 code and resource shrinking, lint gate and unit tests in CI, Dependabot.
- Location: modern single-fix API on Android 11+, 20-second timeout, asynchronous geocoding on Android 13+, postal codes validated.
- Removed the internet permission (websites open in the browser).
- Settings, favourites and shopping list are included in Android backup and device transfer.
- Themed (monochrome) launcher icon.

## 0.4.0
- Stores open in the user's browser instead of an embedded web view (Google Play policy).
- Favourite stores, shopping list with sharing, optional Monday offers reminder.

## 0.3.0
- 32 sources: flyer portals, discounters, supermarkets, hypermarkets, regional, organic and international stores; search by name or region.

## 0.2.0
- Targets Android 16 (API 36); signed app bundle for Google Play; store listing, privacy policy and graphics.

## 0.1.0
- First version: postal code or location, live offer pages of portals and major chains.
