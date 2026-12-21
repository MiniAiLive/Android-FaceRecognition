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

<p align="center">
<img src="" width="240" alt="Face Recognition — live 1:N identification with liveness"/>
&nbsp;
<img src="" width="240" alt="Face Recognition — enroll people with the guided capture coach"/>
&nbsp;
<img src="" width="240" alt="Face Recognition — face attributes, quality and landmarks from a photo"/>
</p>

<p align="center">
<img src="" width="240" alt="Face Recognition — passive liveness check on the camera feed"/>
&nbsp;
<img src="" width="240" alt="Settings"/>
</p>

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

### License capabilities (Recognition + Liveness)

| Capability | Meaning |
| ---------- | ------- |
| **Recognition** | Detection, attributes, quality, templates, 1:1 similarity, and 1:N identification |
| **Liveness** | Passive anti-spoofing on camera frames and stills |

## Contact

<div align="left">
<a target="_blank" href="mailto:info@miniai.live"><img src="https://img.shields.io/badge/email-info@faceplugin.com-blue.svg?logo=gmail" alt="miniai.live"></a>&emsp;
<a target="_blank" href="https://t.me/assam38"><img src="https://img.shields.io/badge/telegram-@FacePluginSupport-blue.svg?logo=telegram" alt="Telegram @assam38"></a>&emsp;
<a target="_blank" href="https://wa.me/+19162702374"><img src="https://img.shields.io/badge/whatsapp-faceplugin-blue.svg?logo=whatsapp" alt="miniai.live"></a>
</div>
