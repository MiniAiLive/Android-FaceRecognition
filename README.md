# MiniAiLive All-In-One-FaceSDK — Android (Fully On-Premise)

## Quick start

- [ ] Download [Lastest Full Code SDK(Recommend)](https://drive.google.com/file/d/1wva-O3OfdKVeNQThxDCZjwJ_BoLFyqPg/view?usp=drive_link)
- [ ] Download [Lasest APK](https://drive.google.com/file/d/1HJw45X0aVMrEmvuD83EXqevyD3yM1UkU/view?usp=drive_link)
- [ ] Open the folder in Android Studio and run `:app` on a **physical** phone
- [ ] The demo shows a license key for `com.miniai.recognition.test`; [contact us](wa.me/+19162702374) for your own `applicationId`

## Introduction

# All-in-One Face SDK

**All-in-One Face SDK** is a comprehensive AI-powered facial biometric solution that combines Face Recognition, Face Liveness Detection, and Face Attribute Analysis into a unified SDK.

## Core Capabilities

### 1. Face Recognition

Advanced facial recognition technology designed to identify and verify individuals using facial biometric information.

- **Face Detection:** Automatically detects and locates faces in images or video streams.
- **1:1 Face Verification:** Compares two facial images to determine whether they belong to the same person.
- **1:N Face Identification:** Searches a facial database to identify potential matches.
- **Face Matching:** Calculates facial similarity scores between facial images.
- **Face Embedding Extraction:** Generates numerical facial representations for biometric comparison and matching.

### 2. Face Liveness Detection

AI-powered face liveness detection designed to distinguish genuine human faces from presentation attacks and spoofing attempts.

- **Live Face Detection:** Determines whether a real person is present in front of the camera.
- **Photo Attack Detection:** Helps detect attempts using printed photographs.
- **Screen Replay Detection:** Helps identify face presentation attacks using digital screens.
- **Spoofing Detection:** Provides an additional security layer against common facial presentation attacks.
- **Liveness Score:** Generates a confidence score to support configurable liveness decision thresholds.

### 3. Face Attribute Analysis

Extracts facial characteristics and visual attributes to support intelligent facial analysis applications.

- **Age Estimation:** Estimates the apparent age of a detected face.
- **Gender Classification:** Predicts gender presentation based on facial appearance.
- **Emotion Recognition:** Analyzes facial expressions and estimates emotional states.
- **Face Quality Assessment:** Evaluates facial image quality for biometric processing.
- **Facial Feature Analysis:** Extracts relevant facial characteristics for downstream applications.

## One SDK. Three Powerful Technologies.

Bring Face Recognition, Face Liveness Detection, and Face Attribute Analysis together with **All-in-One Face SDK** — a unified facial biometric toolkit for building the next generation of AI-powered identity and authentication applications.

### System requirements

| Item | Minimum | Recommended |
| ---- | ------- | ----------- |
| Android | `minSdk 24` (Android 7.0) | Android 10 or newer |
| ABI | `arm64-v8a` or `armeabi-v7a` | `arm64-v8a` |
| RAM | 4 GB | 6 GB or more |
| CPU | 4+ cores | Mid-range SoC from ~2019 or newer |
| Camera | Front camera | 1080p, autofocus |
| Device | Physical device | Same; the emulator is not for camera work |

## Get the library (`facerecognitionsdk.aar`)

`libs/facerecognitionsdk.aar` is empty on GitHub because the binary is too large. Gradle fails fast when the file is missing.

**Download [Lastest Full Code SDK(Recommend)](https://drive.google.com/file/d/1wva-O3OfdKVeNQThxDCZjwJ_BoLFyqPg/view?usp=drive_link)**

Put the file **here** — not in a nested folder:

```text
Android-FaceRecognition/
└── libs/
    └── facerecognitionsdk.aar
```

Use this packaged AAR. The five face models (detection, landmarks, attributes, recognition, liveness) are embedded in its assets. Android does not use the server deepfake pack.

### Screenshots

<div align="center">
  <table>
    <tr>
      <td align="center" width="33%">
        <img src="<img width="1080" height="2340" alt="Screenshot_20261221_204029_MiniAiLive Face" src="https://github.com/user-attachments/assets/94dbfaeb-f645-4fa4-a44e-fbf7bdf6f030" />
" alt="MiniAiLive FaceSDK Main UI" width="100%" />
      </td>
      <td align="center" width="33%">
        <img src="<img width="1080" height="2340" alt="Screenshot_20261221_204525_MiniAiLive Face" src="https://github.com/user-attachments/assets/0ada23d1-9cb7-48a3-b05d-f5abf24bd4d2" />
" width="100%" />
      </td>
      <td align="center" width="33%">
        <img src="<img width="1080" height="2340" alt="Screenshot_20261221_204613_MiniAiLive Face" src="https://github.com/user-attachments/assets/c00e9ab5-9d99-473f-9ca8-c42a804b7e0b" />
" width="100%" />
      </td>
    </tr>
    <tr>
      <td align="center" width="33%">
        <img src="<img width="1080" height="2340" alt="Screenshot_20261221_204700_MiniAiLive Face" src="https://github.com/user-attachments/assets/9cefebfa-ea57-4fb3-8240-bd4d1e1f6169" />
" width="100%" />
      </td>
      <td align="center" width="33%">
        <img src="<img width="852" height="1846" alt="Liveness Check with Live Person Result" src="https://github.com/user-attachments/assets/1bcc9182-439e-468f-8fa5-24fee7f4a5e1" />
" width="100%" />
      </td>
      <td align="center" width="33%">
        <img src="<img width="1080" height="2340" alt="Screenshot_20261221_204718_MiniAiLive Face" src="https://github.com/user-attachments/assets/c6be007c-bbb7-42ac-8123-3e7c2a64fe58" />" alt="Settings" width="100%" />
      </td>
    </tr>
  </table>
</div>

## SDK License

The demo runs as it is: a MiniAiLive key for `com.miniai.recognition.test` is already in the code. Licenses are **offline** — once activated, nothing phones home — and each one is bound to your `applicationId`, so your own app needs its own key.

### Set your SDK license

| What | File | What to find |
| ---- | ---- | ------------ |
| The key itself | [`BuiltInLicense.kt`](app/src/main/java/com/miniai/recognition/test/BuiltInLicense.kt) | `const val KEY` |
| The id it is bound to | [`app/build.gradle`](app/build.gradle) | `applicationId` |

Find this, and put your key in place of the demo one:

```kotlin
const val KEY =
    "MAI1.TUFJMQEAAgAgrj1bxwL8LAf9AswsAgAA+7C....."
```

Rebuild and run. The Settings tab shows the license state, and the engine reports `NOT_ACTIVATED`, `LICENSE_INVALID` or `LICENSE_EXPIRED` when a key does not fit the app.

### How to get a key

[Contact us](wa.me/+19162702374) with the id you will ship. 


## Contact

