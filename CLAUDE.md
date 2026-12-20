# CLAUDE.md

Context for Claude Code sessions working on this repository.

## What this is

A home side project: a Java app that watches a USB webcam (video-conference style) and reports when a cat is
on the table. The owner is an experienced Java developer, so skip basic Java explanations.

## How it works

1. `Webcam` grabs a frame every `--interval-ms` (default 1 s) with OpenCV, dropping a few buffered frames first
   so the image is current.
2. `CatDetector` runs a pre-trained YOLOv8n (COCO, class "cat") through DJL + ONNX Runtime on the CPU and returns
   cat boxes in normalized 0..1 coordinates.
3. `TableRegion.contains(box)` is true when the box's **bottom-center** (roughly the paws) is inside the configured
   table rectangle. This was chosen over box overlap because a sitting cat sticks up above the table edge.
4. `Debouncer` changes state only after `--frames` consecutive frames agree (default 3), to avoid single-frame
   false alarms.
5. On "cat arrived" the frame is saved to `snapshots/`. `--calibrate` saves one frame to `calibration.jpg` and exits,
   so the user can measure the table area.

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
  camera/Webcam.java           OpenCV capture
  detection/CatDetector.java   YOLOv8 via DJL + ONNX Runtime, OpenCV preprocessing
  logic/Box.java               normalized box
  logic/TableRegion.java       on-table check
  logic/Debouncer.java         consecutive-frame state
  logic/YoloDecoder.java       raw YOLOv8 output -> cat boxes (+ NMS)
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
**not yet been seen catching the real cat on camera**.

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
- **Versions:** DJL BOM 0.33.0, `org.openpnp:opencv:4.9.0-0`, JUnit 5.11.4.

## Privacy

Webcam frames show the owner and their home. **Never commit, push, upload or post `calibration.jpg`, `snapshots/`
or any other camera image.** `.gitignore` ignores `*.jpg`, `*.jpeg` and `*.png`.

## Possible next steps

- Confirm detection on the real cat on camera and tune `--confidence` / `--table`.
- A notification when the cat arrives (desktop toast, phone push, sound).
- An optional preview window that draws the table area and detection boxes, to make calibration easier.
- Interactive calibration: click the table corners on the calibration image instead of typing fractions.
