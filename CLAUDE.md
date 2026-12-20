# CLAUDE.md

Context for Claude Code sessions working on this repository.

## What this is

A home side project: a Java app that watches a USB webcam (video-conference style) and reports when a cat is
on the table. The owner is an experienced Java developer, so skip basic Java explanations.

## How it works

1. `Webcam` grabs a frame every `--interval-ms` (default 1 s) with OpenCV, dropping a few buffered frames first
   so the image is current.
2. `CatDetector` crops a roughly square window around the `--table` area (`CropWindow`, 1.4x the table's larger
   side, shifted to stay inside the frame; the whole frame if the table is about that big), runs a pre-trained
   YOLOv8n (COCO, class "cat") on it through DJL + ONNX Runtime on the CPU, and returns cat boxes with confidence in
   normalized 0..1 coordinates of the whole frame. Cats outside the window are never seen, also not by `--debug`.
3. `TableRegion.contains(box)` is true when the box's **bottom-center** (roughly the paws) is inside the configured
   table rectangle. This was chosen over box overlap because a sitting cat sticks up above the table edge.
4. `Debouncer` changes state only after `--frames` consecutive frames agree (default 3), to avoid single-frame
   false alarms.
5. On "cat arrived" the frame is saved to `snapshots/`, the event is appended to `cat-events.log` (`EventLog`) and a
   tray toast plus sound is shown (`Notifier`, off with `--no-notify`). `--debug` prints one line per frame.
6. `--calibrate` saves one frame to `calibration.jpg` with a 0.1 grid and the `--table` area drawn on it
   (`CalibrationOverlay`) and exits, so the user can measure the table area.

## Design decisions

- **Pre-trained model, no training.** COCO already includes "cat". Don't add training code unless asked.
- **Fixed table rectangle from config**, not "dining table" detection: tables seen from above or covered with stuff
  are detected unreliably.
- **Pure logic is kept separate** (`logic/` has no OpenCV/DJL imports) so it's unit-testable without a camera or model.
- **Minimal dependencies:** openpnp OpenCV (native libs bundled) for capture, DJL for inference. JavaCV was
  deliberately not used (much heavier).
- Gradle Kotlin DSL, Java 21 toolchain, JUnit 5.

## Layout

```
src/main/java/com/catdetector/
  App.java                     main loop, calibration mode
  Config.java                  command-line options (record)
  EventLog.java                appends events to cat-events.log
  camera/Webcam.java           OpenCV capture
  camera/CalibrationOverlay.java   grid + table rectangle on calibration.jpg
  detection/CatDetector.java   YOLOv8 via DJL + ONNX Runtime, OpenCV preprocessing, crop to table window
  notify/Notifier.java         tray toast + sound (sound only without a system tray)
  logic/Box.java               normalized box
  logic/Detection.java         box + confidence
  logic/CropWindow.java        window around the table that the model sees
  logic/TableRegion.java       on-table check
  logic/Debouncer.java         consecutive-frame state
  logic/YoloDecoder.java       raw YOLOv8 output -> cat detections (+ NMS)
src/test/java/com/catdetector/logic/   unit tests for logic/
```

## Commands

```bash
./gradlew test
./gradlew run --args="--calibrate"
./gradlew run --args="--table 0.1,0.5,0.8,0.5"
./gradlew run --args="--help"
```

## Status: builds and runs

Built and run for real on Windows 11 (Temurin JDK 21). The build and all unit tests pass. Calibration works, the
DJL zoo model `djl://ai.djl.onnxruntime/yolov8n` downloads and loads, and the detection loop runs on the webcam.
Detection was checked on a public cat photo (one correct box) and on a webcam frame without a cat (no boxes). It has
**not yet been seen catching the real cat live**; it has on recorded frames, see below.

Things learned on the first real run:

- **ONNX Runtime can't run DJL image ops** (`resize`, `toTensor` in the YoloV8 translator fail with "This NDArray
  implementation does not currently support this operation"). So `CatDetector` uses its own translator: OpenCV
  resizes to 640x640 (stretched, no letterbox), converts BGR to RGB, scales to 0..1 and builds the CHW tensor, and
  `logic/YoloDecoder` decodes the raw `[1, 84, 8400]` output (COCO cat = class 15, confidence filter, NMS).
  Don't add the PyTorch engine just for preprocessing.
- **Camera in use by another app** (on Windows: video calls, Aparat, virtual cameras): the camera opens but returns
  only empty frames, and Media Foundation logs error `-1072875772` to native stderr, where Java can't read it.
  `Webcam.grab()` reports this as "probably in use by another app".
- **Camera index on the owner's machine:** 0 is the real webcam. 1 is a virtual camera that shows a black frame
  with a loading spinner.
- **Whole-frame detection missed the real cat.** The owner's table (`--table 0.16,0.35,0.32,0.17`, about 4 m from
  the camera, dim room) is small in the 1280x720 frame, so the cat was only ~30-40 px wide in the 640x640 input:
  live `--debug` showed "no cats" in every frame. On 90 recorded frames (one per second, cat lifted onto the table
  twice) the best cat score was 43% on the whole frame and 86% on the cropped window; in the first visit the crop
  gave 71-86% for 5 frames in a row. The second visit was weaker and uneven (25-70%), and a few frames that may
  have had no cat on the table scored 34-67%. Suggested start: `--confidence 0.3`, then tune with `--debug`.
  Light over the table and a closer or better-aimed camera should help further; YOLOv8s/m is an option if needed.
- **Versions:** DJL BOM 0.33.0, `org.openpnp:opencv:4.9.0-0`, JUnit 5.11.4.

## Privacy

Webcam frames show the owner and their home. **Never commit, push, upload or post `calibration.jpg`, `snapshots/`
or any other camera image.** `.gitignore` ignores `*.jpg`, `*.jpeg` and `*.png`.

## Possible next steps

- Confirm detection on the real cat live (with the crop) and tune `--confidence` / `--table`.
- Phone push notification (desktop toast and sound already exist).
- An optional preview window that draws the table area and detection boxes, to make calibration easier.
- Interactive calibration: click the table corners on the calibration image instead of typing fractions.
