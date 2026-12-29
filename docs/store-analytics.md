# QR Scan usage research

**Recommendation.** Keep QR Scan [offline](../README.md#privacy-and-links). For a rough sense of repeat use, start with Google Play’s active users and device retention. A successful scan can take seconds, so a short visit alone says little about whether the scanner worked.

## Store reports without an analytics SDK

| Console | What the developer can see |
| --- | --- |
| [RuStore Console](https://www.rustore.ru/help/developers/developer-statistics) | Listing views, installs, conversion from view to install, and updates. Breakdowns include app version, device type and manufacturer, and OS version. |
| [Google Play Console → Statistics](https://support.google.com/googleplay/android-developer/answer/139628?hl=en) | First opens, daily and rolling 28-day active users, foreground time, and device retention. Day 7 retention counts devices that opened the app on the seventh day after first opening it. Google adjusts some aggregate figures for users who opt out of sharing data. |
| [AppGallery Connect → Analyze → Distribution analysis](https://developer.huawei.com/consumer/en/doc/app/agc-help-discard-report-0000001100158788/) | Downloads and installs for native Android apps. Huawei describes opens, duration and retention for quick apps. I could not verify equivalent SDK-free reports for this Android app. |

These reports cannot tell us how often people successfully scan a code, use **Capture** after live scanning fails, choose a photo, copy a result or open a link.

## What AppMetrica would change

[AppMetrica](https://appmetrica.yandex.com/docs/en/data-collection/) automatically reports first launches, sessions and device and app characteristics after SDK activation. Measuring scanner actions would require explicit events in the app. For example, a successful scan event could record just the input method and code format. Keep images, decoded text and URLs out of events.

QR Scan’s [manifest](../app/src/main/AndroidManifest.xml) explicitly removes `INTERNET`. Sending analytics would require internet access and a change to the offline privacy promise. The [Android SDK manifest](https://github.com/appmetrica/appmetrica-sdk-android/blob/main/analytics/src/main/AndroidManifest.xml) declares `INTERNET` and `ACCESS_NETWORK_STATE`. The [default advertising ID dependency](https://appmetrica.yandex.com/docs/en/sdk/android/get-ad-id) also declares [`AD_ID`](https://github.com/appmetrica/appmetrica-sdk-android/blob/main/identifiers/src/main/AndroidManifest.xml) and can be excluded.
