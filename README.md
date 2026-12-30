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

## Demo video
[Add link]