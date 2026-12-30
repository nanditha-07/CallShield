# CallShield
An Android safety assistant for "digital arrest" scam calls.

## Challenge requirements
| Requirement | Our feature |
|---|---|
| Works during a call | Floating shield over the call screen |
| Report without ending the call | "Report this caller" button |
| Instant guidance | Red-flag checklist with offline warnings |
| AI-powered | Gemini explains the risk in simple words |
| Alert trusted family | SMS alert from the panel |

## Shield score
Every number starts at 100. The first report is only stored.
Each later report takes off 10 points.
- 90 or below: "Potential Scammer" warning on the next call
- Below 80: report details are copied and the cybercrime portal opens

## Main files
- ShieldService.kt: floating icon, panel and alerts
- AiHelper.kt: AI explanation
- ScoreStore.kt: reports and scores
- CallWatcher.kt: checks incoming numbers

## Limitations
- Scores are stored on one phone; repeated taps simulate different users
- The user submits the cybercrime report themselves
- Caller scores work for normal calls, not WhatsApp calls
- The app does not listen to or record calls

## Setup
Add your Gemini API key in AiHelper.kt, then run it in Android Studio.

## How to test
1. Install on Android 10 or newer and open CallShield.
2. Enter a family number, tap "Save and start shield" and allow
   "Display over other apps". Go back and tap it again.
3. Tap "Turn on caller check" and choose CallShield.
4. Call the phone from a number that is not in its contacts.
5. Tap the shield and tick two red flags. A warning appears.
6. Tap "Report caller" twice. The score becomes 90.
7. Call again. The "Potential Scammer" warning appears.

The v2.0 APK includes live AI answers. If you build from source, add your
own Gemini API key. Without one, "Ask AI" shows offline safety advice.

- ## Download
**[Download the latest CallShield APK](https://github.com/nanditha-07/CallShield/releases/latest)** (v1.1, Android 10 or newer)

| Version | What's in it |
|---|---|
| v1.1 (latest) |Live AI answers enabled|
| v1.0 | First release |
