# Android library

Face-Android loads `libs/miniailive.aar`. The AAR contains `libMiniAiLive.so` for `arm64-v8a`, `armeabi-v7a`, and `x86_64`, plus the packs in `assets/maidata/mobile`.

Package `com.miniai.recognition`. Class `MiniAiLive`. A negative status throws `MiniAiLiveException`. `getCode()` is the status, and `getMessage()` is the error JSON. No face is not an exception: `locateFaces` returns an empty array, and `matchCaptures` returns a null `score` with a null entry in `faces`.

The test app calls `MiniAiLive.open(context)` and, when `BuiltInLicense.KEY` is set, `MiniAiLive.activate`.

## Exports

| Call | Role |
|---|---|
| `MiniAiLive.open` | load packs from the AAR assets |
| `MiniAiLive.close` | release packs |
| `MiniAiLive.activate` | activate a `MAI1.` license key |
| `MiniAiLive.deviceCode` | device code |
| `MiniAiLive.licenseState` | license status JSON |
| `MiniAiLive.locateFaces` | face boxes and confidences |
| `MiniAiLive.readLandmarks` | 68 points and pose |
| `MiniAiLive.estimateTraits` | age, gender, mask, emotion, eye openness |
| `MiniAiLive.assessQuality` | face occlusion score |
| `MiniAiLive.createTemplate` | 512-float template |
| `MiniAiLive.compareTemplates` | match score of two templates |
| `MiniAiLive.matchCaptures` | locate, template, and compare the largest face in each image |
| `MiniAiLive.screenPresentation` | live probability |
| `MiniAiLive.Tracker.open` | start a video tracker |
| `Tracker.enroll` | add a template to the tracker gallery |
| `Tracker.forget` | remove a gallery person |
| `Tracker.reset` | forget tracks and short-time identities, and keep the gallery |
| `Tracker.feedFrame` | detect, track, and identify faces in one frame |
| `Tracker.bestShot` | bitmap of the best frame kept for a track |
| `Tracker.close` | release the tracker |
| `Image.fromBitmap` | bitmap to packed RGB |
| `Image.fromRgb` | packed RGB bytes |
| `Image.fromNv21` | camera NV21 frame, rotated upright |

`MATCH_THRESHOLD` is `0.76425`. `SCREEN_THRESHOLD` is `0.7`.

## Status codes

| Code | Name | Message |
|---|---|---|
| `0` | success | the result |
| `1` | no face | empty faces, or a null match score |
| `-1` | bad argument | `{"error":"BAD_ARGUMENT","message":"face box outside the image"}` |
| `-2` | buffer | internal buffer was too small |
| `-3` | not open | `{"error":"NOT_OPEN"}` |
| `-4` | not licensed | `{"error":"NOT_LICENSED","capability":"liveness"}` |
| `-5` | model | `{"error":"MODEL_NOT_LOADED","model":"screen"}` |
| `-6` | inference | `{"error":"INFERENCE_FAILED"}` |
| `-7` | license | `{"error":"LICENSE_REJECTED","code":3}` |

## License

The device code starts with `MAIMC.`. The key starts with `MAI1.` and must be issued for application `2100`.

| Level | `levelName` | Recognition | Liveness |
|---|---|---|---|
| none | `None` | no | no |
| `0` | `RECOGNITION_ONLY` | yes | no |
| `1` | `LIVENESS_ONLY` | no | yes |
| `2` or higher | `RECOGNITION_LIVENESS` | yes | yes |

Detection and landmarks need a valid license. The license level is not checked for those two calls. Traits, quality, templates, and the tracker need recognition. Liveness needs the liveness capability.

```json
{"licensed": false, "level": -1, "levelName": "None", "recognition": false, "liveness": false, "label": "Not licensed"}
```

```json
{"licensed": true, "level": 2, "levelName": "RECOGNITION_LIVENESS", "recognition": true, "liveness": true, "label": "RECOGNITION_LIVENESS"}
```

## Use

```java
import com.miniai.recognition.MiniAiLive;

MiniAiLive.open(context);
MiniAiLive.activate(licenseText);

String device = MiniAiLive.deviceCode(context);
String state = MiniAiLive.licenseState();

MiniAiLive.Image image = MiniAiLive.Image.fromBitmap(bitmap);
MiniAiLive.Face[] faces = MiniAiLive.locateFaces(image);
MiniAiLive.Box box = faces[0].box;
float confidence = faces[0].confidence;

String landmarks = MiniAiLive.readLandmarks(image, box);
String traits = MiniAiLive.estimateTraits(image, box);
String quality = MiniAiLive.assessQuality(image, box);
String screen = MiniAiLive.screenPresentation(image, box);
float[] template = MiniAiLive.createTemplate(image, box);
float score = MiniAiLive.compareTemplates(template, otherTemplate);
boolean same = score >= MiniAiLive.MATCH_THRESHOLD;
String match = MiniAiLive.matchCaptures(image, otherImage);

try (MiniAiLive.Tracker tracker = MiniAiLive.Tracker.open(null)) {
    tracker.enroll("alice", template);
    String frame = tracker.feedFrame(
        MiniAiLive.Image.fromNv21(nv21, width, height, rotation), seconds);
    Bitmap shot = tracker.bestShot(1);
}
```

Pass the box from `locateFaces` unchanged. Camera frames use `fromNv21`. `rotationDegrees` turns the frame clockwise to upright.

## Locate faces

Sample box on the 637 x 796 image: left `244.3`, top `102.51`, width `95.48`, height `132.68`, confidence `0.85425`.

```json
{
  "faces": [
    {
      "box": {"left": 244.3, "top": 102.51, "width": 95.48, "height": 132.68},
      "confidence": 0.85425
    }
  ]
}
```

`Face.box` uses those same pixels. An image with no face returns an empty array.

## Landmarks

```json
{"points": [[244.04, 153.99], [246.48, 167.93], [246.25, 181.09]], "count": 68, "pose": {"yaw": 2.24, "pitch": -2.45, "roll": -1.45}}
```

`points` has 68 entries, `[x, y]`, in image pixels. The example shows the first three points from the sample face. `pose` is yaw, pitch, and roll in degrees. The Attribute screen reads pose from this landmark result.

## Traits

```json
{
  "age": 18.48,
  "gender": "MALE",
  "gender_score": 0.01942,
  "mask": false,
  "mask_score": 0.00466,
  "emotion": "NEUTRAL",
  "emotion_score": 0.38571,
  "eyes": {
    "image_left": {"openness": 0.19888},
    "image_right": {"openness": 0.68155}
  }
}
```

`gender` is `FEMALE` or `MALE`. `mask` is true or false. Eye openness is measured on the left and right halves of the upper face.

## Quality

```json
{"occlusion": 0.00067}
```

`occlusion` is 0..1. Higher means more of the face is covered.

## Templates

`createTemplate` returns 512 floats. The sample face starts with `0.057134, 0.035902, 0.036474, 0.043692`.

| Compare | Score |
|---|---|
| Sample face vs the second image | 0.92032 |
| Sample face vs itself | 0.99998 |
| Match point | 0.76425 |

A mobile template cannot be compared with a desktop template. Store the 512 floats as little-endian float32 values.

## Match two images

```json
{
  "score": 0.92032,
  "matched": true,
  "faces": [
    {
      "box": {"left": 244.3, "top": 102.51, "width": 95.48, "height": 132.68},
      "confidence": 0.85425
    },
    {
      "box": {"left": 82.86, "top": 59.36, "width": 127.97, "height": 183.94},
      "confidence": 0.92015
    }
  ]
}
```

When the first image has no face:

```json
{
  "score": null,
  "matched": false,
  "faces": [
    null,
    {
      "box": {"left": 244.3, "top": 102.51, "width": 95.48, "height": 132.68},
      "confidence": 0.85425
    }
  ]
}
```

## Liveness

```json
{"score": 0.96841}
```

The score is the remapped mean live probability. If the mean is greater than `0.98`, `score = 0.6 + (mean - 0.98) * 20`. Otherwise `score = mean / 0.98 * 0.5`. A score of at least `0.7` is live.

## Video tracker

`Tracker.open(null)` uses the default settings. The config keys and defaults are the same as the desktop tracker: `min_face_size` 40, `iou_threshold` 0.25, `min_hits` 3, `max_lost_seconds` 1.0, `samples_max` 5, `embed_interval_seconds` 0.3, `reidentify_seconds` 1.0, `max_embeds_per_frame` 1, `quality_interval_seconds` 0.5, `match_threshold` null, `split_ratio` 0.6, `split_confirmations` 2, `min_identity_size` 48, `short_time_identification` true, `outdate_seconds` 10.0, `smoothing` 0.6, `fps` 25.0.

On this build, track `quality` is the detector confidence. Frame 2, with `alice` enrolled from the same image:

```json
{
  "frame_id": 2,
  "timestamp": 0.08,
  "tracks": [
    {
      "track_id": 1,
      "box": {"left": 244.3, "top": 102.51, "width": 95.48, "height": 132.68},
      "confidence": 0.85425,
      "confirmed": true,
      "hits": 3,
      "person_id": "alice",
      "similarity": 0.99998,
      "sti_id": null,
      "quality": 0.85425,
      "templates": 1
    }
  ],
  "events": [
    {
      "type": "match_found",
      "track_id": 1,
      "timestamp": 0.08,
      "frame_id": 2,
      "box": {"left": 244.3, "top": 102.51, "width": 95.48, "height": 132.68},
      "person_id": "alice",
      "similarity": 0.99998,
      "sti_id": null
    },
    {
      "type": "tracking",
      "track_id": 1,
      "timestamp": 0.08,
      "frame_id": 2,
      "box": {"left": 244.3, "top": 102.51, "width": 95.48, "height": 132.68},
      "person_id": "alice",
      "similarity": 0.99998,
      "sti_id": null
    }
  ]
}
```

Frames before the third hit return empty `tracks` and `events`. `bestShot` returns null when the track is not live. Event types are `tracking`, `track_lost`, `match_found`, `identity_unknown`, and `person_outdated`. The best shot of a live track on the sample face is 137 x 187 pixels.

A lost track:

```json
{
  "type": "track_lost",
  "track_id": 1,
  "timestamp": 1.16,
  "frame_id": 29,
  "box": {"left": 244.3, "top": 102.51, "width": 95.48, "height": 132.68},
  "person_id": "alice",
  "similarity": 0.99998,
  "sti_id": 1
}
```

An outdated short-time identity:

```json
{"type": "person_outdated", "track_id": -1, "timestamp": 11.2, "frame_id": 280, "box": null, "person_id": null, "similarity": null, "sti_id": 1}
```

## Test app

The library calls stay separate. The Face-Android screens group them. The app opens on a home screen with a hero image and one card per feature; there is no bottom navigation. Every SDK call runs on one engine thread (`Engine.executor`).

| Screen | Input | Calls |
|---|---|---|
| Face Recognition | in-app camera photo or gallery | `locateFaces`, then `createTemplate` and `compareTemplates` on every face, best match per face |
| Enrolled People | in-app camera photo or gallery | `locateFaces` and `createTemplate` to enroll the largest face |
| Face Attributes | in-app camera photo or gallery | `locateFaces`, then `readLandmarks`, `estimateTraits`, and `assessQuality` for every face |
| Liveness Detection | live camera only | per frame: `Image.fromNv21`, `locateFaces`, then `screenPresentation` on the single face |
| Settings | — | `deviceCode` and `licenseState` |

Attribute draws each box and the 68 landmark points, and lists pose, traits, and quality; the raw JSON is one tap away. Traits and quality need a recognition license. Liveness needs the liveness capability.

### Decision scores

Settings stores three values in shared preferences (`Prefs`). They are read when a result is decided, so a change applies to the next photo or check.

| Setting | Default | Range | Used by |
|---|---|---|---|
| Match score | `0.76425` (`MATCH_THRESHOLD`) | 0.30 – 0.99 | a face matches an enrolled person when similarity ≥ this |
| Liveness score | `0.7` (`SCREEN_THRESHOLD`) | 0.10 – 0.99 | the check passes when the mean score ≥ this |
| Frames per check | `10` | 3 – 30 | consecutive well-placed frames averaged for one liveness verdict |

### Live liveness check

The check needs exactly one face, centered and large enough in the frame. Any frame without that resets the count. When enough frames are collected, their scores are averaged and compared with the liveness score; the camera stops and the last frame stays on screen with the verdict.

### Branding

Replace these placeholders with your own files of the same name (delete the `.xml` placeholder first, or the build reports a duplicate resource):

| File | Where it shows |
|---|---|
| `res/drawable/ic_logo` | header logo and launcher icon |
| `res/drawable/hero_image` | home hero card, center-cropped, 208 dp tall |
| `res/drawable/ic_feature_identify` / `_people` / `_attribute` / `_liveness` / `_settings` | icons on the five home cards, shown at 24 dp inside a 48 dp tile |

Colors are in `res/values/colors.xml` and text in `res/values/strings.xml`.
