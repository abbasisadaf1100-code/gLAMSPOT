# GlamSpot installable web app (iPhone, Android, desktop)

This is a static PWA prototype with the restored native flow: salon detail → date and time → service → sample total → confirm → bookings. The six sample listings reuse the Android photos and sample prices. A simulated salon inbox can accept, reject or complete bookings; customers can cancel or rate completed bookings. Local fictional salon registrations and approvals reuse the same booking screen.

**Test boundaries:** guest and verified-account practice records are stored in separate browser-local namespaces. The web app does not read or write real Firestore appointments, roles or loyalty points. It does not synchronize bookings with Android or other devices. No payment or real SMS is implemented. GPS suggests one of two sample cities on explicit request; coordinates are not saved. The optional public WhatsApp contact is disabled until configured with permission.

## Firebase email sign-in

Register a Web app in Firebase project `glamspot-b6857` using Project settings → Your apps → Web. Use the public Web SDK configuration in `config.js` (not Android google-services.json). Firebase Hosting can also return its public project config through the reserved init.json endpoint. Keep Email/Password enabled and verify the hosting domain is authorized. Never put admin keys, SMTP credentials, private phone numbers or service account JSON in the repository. Sign-in, registration, email verification refresh, password reset and sign-out use the Firebase Web SDK.

## Test hosting and iPhone installation

Use an HTTPS static host, preferably Firebase Hosting on the existing free plan for this marketplace prototype. The repository's `docs/` directory is the site's public folder; use the included root `firebase.json` and only deploy Hosting (not database rules or functions). Do not upgrade billing or enable paid products. For a temporary public demo only, a GitHub Pages site can also serve `docs/`, subject to applicable hosting terms.

Open the HTTPS URL in Safari on an iPhone, tap Share → Add to Home Screen, enable Open as Web App if available, and tap Add. No APK or native iOS signature is needed for this PWA; it is not an App Store application.

The app shell and sample photos can be cached for repeat offline guest testing; authentication needs connectivity. A real iPhone test and Firebase registration/verification test are required before calling the deployment ready.

## Local verification

`node --test docs/model.test.mjs` checks booking lifecycle, double booking, cancellation, rejected bookings, approved salons, input validation, and saved salons. Serve the folder through localhost HTTP for local browser testing; opening the HTML file directly is not supported.
