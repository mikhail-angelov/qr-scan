# QR Scan publishing research

## Shared listing source

**Recommendation.** Keep one reviewed set of UTF-8 files per locale under `fastlane/metadata/android/<locale>/`. Use `en-US` and `ru-RU` for both [AppGallery Connect](https://developer.huawei.com/consumer/en/doc/appgallery-connect-references/agcapi-reference-langtype-0000001158245079/) and [Google Play](https://support.google.com/googleplay/android-developer/answer/9844778?hl=en). Copy the same text into AppGallery first. Keep separate store files only where the content differs. [Supply](https://docs.fastlane.tools/actions/supply/) targets Google Play.

| [Supply field files](https://github.com/fastlane/fastlane/blob/master/supply/lib/supply.rb) | [Huawei write API](https://developer.huawei.com/consumer/en/doc/appgallery-connect-references/agcapi-language-info-update-0000001158245057/) and character limit | [Play listing](https://support.google.com/googleplay/android-developer/answer/9859152?hl=en) and [release notes](https://support.google.com/googleplay/android-developer/answer/9859348?hl=en) limit |
| --- | --- | --- |
| `title.txt` | `appName` 64 in API | 30 |
| `short_description.txt` | `briefInfo` 80 | 80 |
| `full_description.txt` | `appDesc` 8,000 | 4,000 |
| `changelogs/<versionCode>.txt` | `newFeatures` 500 | 500 per language |

Use the Play limits for shared copy. Keep the title aligned with the installed name. Use the integer [Gradle version code](../app/build.gradle.kts) for each release. [Supply](https://docs.fastlane.tools/actions/supply/) sorts screenshots alphanumerically and replaces the existing set on upload. Keep complete sets numbered `01.png`, `02.png` and so on.

## Phone assets

Paths are relative to each locale. The limits below come from [Huawei’s mobile asset table](https://developer.huawei.com/consumer/en/doc/agc-release_app) and [Google Play’s preview asset requirements](https://support.google.com/googleplay/android-developer/answer/9866151?hl=en).

| File under `images/` | AppGallery | Google Play |
| --- | --- | --- |
| `icon.png` | One square PNG or WebP, 216 or 512 px, ≤2 MB | 512 × 512, 32-bit PNG with alpha, ≤1,024 KB |
| `phoneScreenshots/` | 3–8 PNG, JPEG or WebP, ≤5 MB each. Huawei lists 450 × 800 or 800 × 450 and a 320–3,840 px side range. | 2–8 JPEG or opaque 24-bit PNG, ≤8 MB each. Each side 320–3,840 px, long side ≤2.3 times the short side. |
| `featureGraphic.png` | No equivalent required in the mobile table | 1,024 × 500, opaque 24-bit PNG or JPEG |

**Recommendation.** Use a shared 512 px icon. Prepare four real 1,080 × 1,920 portrait screenshots per language under 5 MB each for Play recommendation eligibility. Use 450 × 800 exports for Huawei if its console requires the listed portrait dimensions. Use synthetic scan data and keep release screenshot protection enabled. [MainActivity](../app/src/main/java/com/bconf/qrscan/MainActivity.kt) sets `FLAG_SECURE`.

## Privacy and declarations

- [Huawei Android release guide](https://developer.huawei.com/consumer/en/doc/app/agc-help-releaseapkrpk-0000001106463276/) lists privacy statement and privacy rights URLs. Prepare an accessible policy and a working way to submit rights requests. Explain camera use if the console requests a sensitive permission description.
- [Google Play](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en) requires a public, non-geofenced, read-only policy page outside a PDF, linked in Play Console, plus policy text or a link in the app. Identify the app or publisher, give a privacy contact, and describe access, use, sharing, security, retention and deletion. Play also requires a [support email](https://support.google.com/googleplay/android-developer/answer/9859152?hl=en).
- Complete [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en) for publication even with zero collection. On-device processing alone is excluded. Check SDKs and transfers to other apps, including whether the user explicitly initiated and reasonably expected each transfer. [QR Scan](../README.md) processes images locally, copies results on request and hands selected HTTPS links to another app. Describe these actions and the [optional camera access](../app/src/main/AndroidManifest.xml) in both languages.

## Release and territory decisions

- **AppGallery first.** Use one [release-signed APK](https://developer.huawei.com/consumer/en/doc/app/agc-help-releaseapkrpk-0000001106463276/) for this standard app. Huawei also supports [AAB through App Signing](https://developer.huawei.com/consumer/en/doc/app/agc-help-releasebundle-0000001100316672/). Keep private keys, credentials and build outputs outside listing metadata.
- **RuStore.** Reuse the [same signed APK for cross-store updates](https://www.rustore.ru/help/developers/publishing-and-verifying-apps/app-publication/new-version-app). The [listing requirements](https://www.rustore.ru/help/developers/publishing-and-verifying-apps/app-publication) match the shared 30, 80 and 4,000 character limits. Use the Russian listing, the 512 × 512 icon with a fully filled background and four original 1080 × 1920 phone screenshots. RuStore requires at least three phone screenshots. Keep each PNG under 3 MB. Review the [data declaration](https://www.rustore.ru/help/developers/publishing-and-verifying-apps/app-publication/new-version-app/declare-app-permissions/how-to-declare-permissions) for camera and photo access.
- **Google Play.** A [new app requires an AAB](https://support.google.com/googleplay/android-developer/answer/9859348?hl=en). Sign the bundle with the upload key. For cross-store updates, retain the package ID, coordinate increasing version codes and configure [Play App Signing](https://developer.android.com/studio/publish/app-signing) with the same app signing key used for the Huawei APK.
- **Territories.** Choose countries separately from languages. For mainland China, check [Huawei’s filing rules](https://developer.huawei.com/consumer/en/doc/app/80301/) and [Simplified Chinese naming requirements](https://developer.huawei.com/consumer/en/doc/app/agc-help-releaseapkrpk-0000001106463276/) before enabling distribution. [Google Play’s Russia notice](https://support.google.com/googleplay/android-developer/answer/11950272?hl=en) allows new free apps and free updates while billing is paused.

## QR Scan distribution choice

The first AppGallery listing targets Russia only. Choose selected regions, select Russia, and leave automatic additions off in [AppGallery Connect](https://developer.huawei.com/consumer/en/doc/app/agc-help-release-app-area-0000002313510997/). The [Russian distribution overview](https://developer.huawei.com/consumer/ru/appgallery) describes the business model, region and privacy settings. Store languages are independent of this choice.

The Google Play preparation assumes a free app. [Google Play's regional billing notice](https://support.google.com/googleplay/android-developer/answer/11950272?hl=en) allows new free apps and updates for users in Russia. Confirm account access and distribution countries separately. [New personal accounts](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en) created after November 13, 2023 need at least 12 closed-test participants opted in continuously for 14 days before applying for production access.
