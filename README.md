# MiniAiLive All-in-One Face SDK for Android

**Fully on-premise facial biometric SDK for Android.** The SDK brings together face recognition, face liveness detection, and face attribute analysis in one Android integration.

## Quick start

- [ ] Download the [Latest Full Code SDK (recommended)](https://drive.google.com/file/d/1wva-O3OfdKVeNQThxDCZjwJ_BoLFyqPg/view?usp=drive_link).
- [ ] Download the [Latest APK demo](https://drive.google.com/file/d/1HJw45X0aVMrEmvuD83EXqevyD3yM1UkU/view?usp=drive_link).
- [ ] Open the project in Android Studio.
- [ ] Connect a **physical Android device**, then build and run the `:app` configuration.
- [ ] The demo includes a license key for the `com.miniai.recognition.test` application ID. Contact us to request a license for your own `applicationId`.

## Introduction

MiniAiLive All-in-One Face SDK is an AI-powered facial biometric solution that combines three core capabilities in a unified Android SDK:

1. **Face Recognition** — facial detection, verification, identification, matching, and embedding extraction.
2. **Face Liveness Detection** — analysis intended to help distinguish a live person from common presentation attacks.
3. **Face Attribute Analysis** — facial attribute and image-quality analysis.

The SDK is designed for developers building identity verification, authentication, access-control, digital-onboarding, and other facial biometric applications.

## Core capabilities

### 1. Face Recognition

Facial recognition capabilities for identifying and verifying individuals using facial biometric information.

- **Face Detection:** Detects and locates faces in images or video frames.
- **1:1 Face Verification:** Compares two facial images to assess whether they belong to the same person.
- **1:N Face Identification:** Searches a facial database for potential matches.
- **Face Matching:** Calculates a facial similarity score between facial images.
- **Face Embedding Extraction:** Generates numerical facial representations for biometric comparison and matching.

### 2. Face Liveness Detection

Face liveness analysis designed to help distinguish genuine users from presentation attacks.

- **Live Face Detection:** Analyzes whether a face appears to come from a live person.
- **Photo Attack Detection:** Helps detect presentation attempts using printed photographs.
- **Screen Replay Detection:** Helps identify presentation attempts using images or video displayed on a screen.
- **Spoofing Detection:** Adds a security layer against supported facial presentation attacks.
- **Liveness Score:** Provides a score that can be used with an application-defined decision threshold.

### 3. Face Attribute Analysis

Facial attribute and image analysis for supported downstream application use cases.

- **Age Estimation:** Estimates the apparent age of a detected face.
- **Gender Classification:** Predicts gender presentation from facial appearance.
- **Emotion Recognition:** Analyzes facial expressions and estimates emotional states.
- **Face Quality Assessment:** Evaluates facial image quality for biometric processing.
- **Facial Feature Analysis:** Extracts supported facial characteristics for downstream applications.

> **Note:** The availability and performance of individual capabilities depend on the SDK version, model, input quality, and configuration. Validate each capability in your target environment before relying on it in production.

## One SDK. Three Powerful Technologies.

Bring Face Recognition, Face Liveness Detection, and Face Attribute Analysis together with MiniAiLive All-in-One Face SDK — a unified facial biometric toolkit for Android applications.

## System requirements

| Item | Minimum | Recommended |
| --- | --- | --- |
| Android | `minSdk 24` (Android 7.0) | Android 10 or newer |
| ABI | `arm64-v8a` or `armeabi-v7a` | `arm64-v8a` |
| RAM | 4 GB | 6 GB or more |
| CPU | 4 or more cores | Mid-range SoC from approximately 2019 or newer |
| Camera | Front-facing camera | 1080p camera with autofocus |
| Device | Physical Android device | Physical Android device |

**Note:** The Android emulator is not recommended for camera-based testing. Actual performance depends on the device, camera, operating-system version, and workload.

## Get the SDK library (`facerecognitionsdk.aar`)

The `libs/facerecognitionsdk.aar` file is not included in this GitHub repository because the binary is too large. Download the full SDK package and place the AAR in the project's `libs` directory.

**[Download the Latest Full Code SDK (recommended)](https://drive.google.com/file/d/1wva-O3OfdKVeNQThxDCZjwJ_BoLFyqPg/view?usp=drive_link)**

The expected project structure is:

```text
Android-FaceRecognition/
└── libs/
    └── facerecognitionsdk.aar
```

Place `facerecognitionsdk.aar` directly inside `libs/` — do not put it in a nested directory.

According to the SDK package structure, the five face models (detection, landmarks, attributes, recognition, and liveness) are embedded in the AAR's assets. The Android package does not use the server deepfake model pack.

## Screenshots

<div align="center">
  <table>
    <tr>
      <td align="center" width="33%">
        <img width="100%" alt="MiniAiLive Face SDK Main UI" src="https://github.com/user-attachments/assets/94dbfaeb-f645-4fa4-a44e-fbf7bdf6f030" />
      </td>
      <td align="center" width="33%">
        <img width="100%" alt="MiniAiLive Face SDK Screenshot 2" src="https://github.com/user-attachments/assets/0ada23d1-9cb7-48a3-b05d-f5abf24bd4d2" />
      </td>
      <td align="center" width="33%">
        <img width="100%" alt="MiniAiLive Face SDK Screenshot 3" src="https://github.com/user-attachments/assets/c00e9ab5-9d99-473f-9ca8-c42a804b7e0b" />
      </td>
    </tr>
    <tr>
      <td align="center" width="33%">
        <img width="100%" alt="MiniAiLive Face SDK Screenshot 4" src="https://github.com/user-attachments/assets/9cefebfa-ea57-4fb3-8240-bd4d1e1f6169" />
      </td>
      <td align="center" width="33%">
        <img width="100%" alt="Liveness Check with Live Person Result" src="https://github.com/user-attachments/assets/1bcc9182-439e-468f-8fa5-24fee7f4a5e1" />
      </td>
      <td align="center" width="33%">
        <img width="100%" alt="MiniAiLive Face SDK Settings" src="https://github.com/user-attachments/assets/c6be007c-bbb7-42ac-8123-3e7c2a64fe58" />
      </td>
    </tr>
  </table>
</div>

## SDK license

The demo project includes a MiniAiLive license key configured for the `com.miniai.recognition.test` application ID.

Licenses are **offline**: after activation, the SDK does not need to contact a licensing server. Each license is bound to its designated `applicationId`, so an application using a different ID needs its own license key.

### Configure your SDK license

| Item | File | What to update |
| --- | --- | --- |
| License key | [`BuiltInLicense.kt`](app/src/main/java/com/miniai/recognition/test/BuiltInLicense.kt) | `const val KEY` |
| Application ID | [`app/build.gradle`](app/build.gradle) | `applicationId` |

In `BuiltInLicense.kt`, replace the demo key with the license key issued for your application:

```kotlin
const val KEY =
    "YOUR_APPLICATION_LICENSE_KEY"
```

Make sure the `applicationId` in `app/build.gradle` matches the application ID associated with your license. Then rebuild and run the application.

The Settings tab displays the license state. The engine may report statuses such as `NOT_ACTIVATED`, `LICENSE_INVALID`, or `LICENSE_EXPIRED` when the license is missing, invalid, or expired.

### Request a license

To request a license for your application, contact us and provide the exact `applicationId` you plan to use in your release.

## Contact

For SDK downloads, licensing, technical questions, integration support, or business inquiries, contact the MiniAiLive team:

- **Email:** `YOUR_SUPPORT_EMAIL@example.com` *(replace with your official support email)*
- **WhatsApp:** [+1 916-270-2374](https://wa.me/19162702374)
- **Telegram:** [YOUR_TELEGRAM_USERNAME_OR_LINK](https://t.me/YOUR_TELEGRAM_USERNAME)

Please include your application ID, Android version, device model, SDK version, and a brief description of the issue when requesting technical support. Do not send license keys or other secrets in public GitHub issues.
