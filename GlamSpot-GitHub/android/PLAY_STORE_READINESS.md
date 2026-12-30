# Google Play readiness

## App identity and signing

- Android application ID: `com.abbasisadaf1100.glamspot`.
- Keep one permanent upload keystore in a private, backed-up location. Losing it can block future updates.
- Use Android Studio's **Generate Signed Bundle / APK** wizard, or configure signing through a protected CI secret store.
- Register the release signing SHA-256 certificate in Firebase before testing phone authentication on release builds.
- Build an Android App Bundle (`.aab`) for Play Console. Do not upload a debug APK.

## Required product work

- Review, build, and exercise the new Firestore marketplace data source, then deploy production Firestore security rules.
- Store user profiles and roles by Firebase UID. Salon-owner requests need a review/approval path; the client must not be able to grant itself owner privileges.
- Make booking creation atomic across devices so two customers cannot reserve the same salon slot.
- Add owner verification, service/listing moderation, customer support and abuse reporting.
- Replace fictional salon seed data with salons that agreed to be listed. Remove all sample ratings and reviews.
- Add privacy policy, account/data deletion flow, contact/support details, accurate Data safety disclosures, content rating, app screenshots, and store listing text.
- Test on supported Android versions and real devices, including phone-auth SMS delivery, offline behavior, booking conflicts, owner access, cancellation, and push notifications.

## Current blockers

The ZIP was generated from an AI Studio Android project. Its former Firebase config was a fake placeholder and has been removed from the app directory. The Firebase project now has a registered Android client, but the downloaded config file still needs to be placed at `app/google-services.json`.

The Firebase project has Phone sign-in enabled and a Firestore database in Mumbai. The deployed Firestore rules are production-mode deny-all; this is safe but means the app cannot use Firestore yet. A starter ruleset is checked in but is not deployed.

Firebase Authentication has been wired into the phone verification flow. A Firestore client data source and owner role request flow are present in the workspace, but neither has been built or exercised here, and the deployed database rules still deny access. Do not publish until those marketplace data and access-control paths are verified and an admin approval workflow exists.
