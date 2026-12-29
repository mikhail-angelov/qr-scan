# QR Scan · Google Play Console

Upload the signed app-release.aab. The fastlane/metadata/android folder contains the en-US and ru-RU listings. Select distribution countries separately in Play Console. Listing languages do not select countries.

| Field | Suggested answer |
| --- | --- |
| Package | com.bconf.qrscan |
| Type and category | App, Tools |
| Price | Free, no in-app purchases |
| Support | mikhail.angelov@gmail.com |
| Privacy policy | https://mikhail-angelov.github.io/qr-scan/privacy/#en |
| Ads | No |
| Access | No login or special access instructions |
| Accounts | No account creation |
| Permissions | Camera for on-device scanning. The system photo picker works without camera access. |

The policy address is planned. Publish the page and check anonymous access before submitting. If the hosted URL changes, update the listing.

## Data safety review

The current app has no internet permission, analytics, ads or remote storage. Camera frames and selected photos are processed on the device. QR Scan does not store scan history. The suggested declaration for this build is no collection and no sharing, subject to the current definitions in Play Console. Copy and Open link are explicit user actions that hand data to the system clipboard or an external handler. Review these flows, email support and the final SDK inventory before certifying the form.

Complete the audience and content rating questionnaires using your actual audience and business decisions. If the account needs closed testing, complete that step before applying for production. See docs/publishing-research.md in the repository.

## Signing decision

To let users update across stores, the Play app signing certificate must match the one on the AppGallery APK. Signing the uploaded bundle alone does not ensure this. The current key also signs 2FA. Decide how to handle that shared key before configuring Play App Signing. Keep private keys and password files out of the submission folder.
