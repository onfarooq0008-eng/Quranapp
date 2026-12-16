# Quran Book

An offline Quran reader for Android that feels like a printed book: paper pages, a spine on the
right, right-to-left page turning, a chapter-opening page for every surah and a thin gold frame.

- Kotlin + Jetpack Compose, min SDK 26, target SDK 36
- Arabic text (Uthmani, Amiri Quran font) with English or Urdu translation, all bundled offline
- Surah index with search, bookmarks, page slider, resume where you stopped
- Three page colours (Paper, Sepia, Night) and adjustable text size

Text data: [`quran-json`](https://www.npmjs.com/package/quran-json) (Tanzil-based). Font: Amiri Quran (OFL).
Please verify the text against a trusted mushaf before publishing.

## Build locally
Open the folder in Android Studio (Meta 2024.3+) or run `gradle :app:assembleDebug` (Gradle 8.11.1, JDK 17).

## GitHub Actions (`.github/workflows/android.yml`)
| Job | When | Output |
|---|---|---|
| Debug APK | every push, PR, manual run | `QuranBook-debug-apk` artifact |
| Signed release AAB | push to main/master, `v*` tags, manual run | `QuranBook-release-aab` artifact (+ attached to the GitHub Release on tags) |

### Signing secrets
Create a keystore once (keep it safe, you need the same one for every Play update):

```bash
keytool -genkeypair -v -keystore release.jks -alias quran -keyalg RSA -keysize 2048 -validity 10000
base64 -w 0 release.jks > keystore.b64      # macOS: base64 -i release.jks -o keystore.b64
```

Then in GitHub: Settings > Secrets and variables > Actions, add:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | contents of `keystore.b64` |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | `quran` (or your alias) |
| `KEY_PASSWORD` | key password |

`versionCode` is set from the workflow run number automatically. Change `versionName` in `app/build.gradle.kts`.
Release: `git tag v1.0.0 && git push origin v1.0.0`.

Before publishing, change the `applicationId` (`com.umarfarooq.quranbook`) if you want a different package name.
