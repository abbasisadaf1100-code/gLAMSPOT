# GlamSpot Android

The standard app includes six explicitly fictional demo listings for authenticated testers (four Hyderabad, two Karachi), using bundled salon photos. The Demo booking test screen supports local customer requests, simulated salon acceptance/rejection, completion, cancellation, a one-time test rating and fictional salon registration/approval. All sample records are local per account and device, not shared across devices. They are not Firestore records and cannot create a real reservation or payment.

To enable the optional demo WhatsApp contact, configure the Gradle user-home `gradle.properties` with `glamspotDemoContact=+<countrycode><number>` (an authorized number in international format). Keep this property outside the repository. Without it, the demo contact button is disabled. WhatsApp opens a chat and never sends a message automatically.

GlamSpot is an Android marketplace prototype for discovering beauty salons in Pakistan and booking services in PKR. It has customer and salon-owner screens, local Room storage, Firebase phone authentication, appointment flows, reviews, notifications, and loyalty features.

## Open the project

Open this folder in Android Studio and let Gradle sync. Android Studio's normal debug signing is used for debug builds. The standard debug and release builds use email/password by default. Debug also offers Firebase fictional phone-number testing. Release does not show or allow mobile OTP. For local-only demo tests, explicitly build with -PglamspotDemo=true; this flag is ignored in release builds.

## Connect the Firebase project

The registered Android application ID is `com.abbasisadaf1100.glamspot`. Use the intended Firebase project for your environment.

1. Download the Android `google-services.json` file for **GlamSpot Android** from Firebase Project settings.
2. Save it as `app/google-services.json`.
3. In Firebase Authentication, Phone is enabled. Add the release signing SHA-256 fingerprint before release testing.
4. The narrow [profile-only rules](firestore.profile.rules) support verified customers' own profiles. The broader [candidate rules](firestore.rules) are not deployment-ready and require a security review and integration tests.

`google-services.json` is ignored by Git in this workspace. Never add service account credentials, private keys, or signing keystores to GitHub.

## Current product boundary

The standard app uses verified Firebase email sign-in. A Firestore data source exists for salon listings, services, bookings, slot locks and reviews, but production access remains restricted to customer profiles pending a rules review. Notifications and loyalty remain local. The demo salon approval desk simulates operations; it does not grant real roles.

The database seed data is for debug previews only. Replace it with salons that have agreed to be listed, and remove all sample reviews before publishing. The new Firestore layer has not been built or exercised in this environment, so it is not ready for production use.

## Play release

The app targets API 36. Use Android Studio's **Build → Generate Signed Bundle / APK** wizard to create or select a permanent upload keystore and build the Play App Bundle. Keep the keystore and its passwords private and backed up; do not commit them to GitHub.

See [PLAY_STORE_READINESS.md](PLAY_STORE_READINESS.md) for the remaining launch work.

## Live OTP and device location (development copy)

- Build a standard debug APK for Firebase email authentication. Enable Email/Password in Firebase Authentication. Email registration requires verification before account profile creation. Password reset is provided. Debug mobile OTP needs a configured fictional +165055501xx number and the debug signing certificate; keep real SMS disabled.
- Real SMS delivery requires linked billing. Do not enable billing or paid resources for this project.
- The customer home's **Use my location** action requests foreground-only location permission and resolves a city through the device geocoder. A failure or refusal leaves manual city/area filtering available. The app does not store device coordinates. City matching is not a distance-based nearby-salon calculation.
- The candidate Firestore rules remove an invalid appointment-rule variable and bind review creation to the existing review identifier convention. They are NOT deployed, tested, or approved for production. Review rules and run emulator integration tests before deployment.
- Run demo UI tests with the explicit demo build flag; use the standard debug build to exercise Firebase sign-in.

