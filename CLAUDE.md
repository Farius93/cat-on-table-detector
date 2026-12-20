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
  detection/CatDetector.java   YOLOv8 via DJL
  logic/Box.java               normalized box
  logic/TableRegion.java       on-table check
  logic/Debouncer.java         consecutive-frame state
src/test/java/com/catdetector/logic/   unit tests for logic/
```

## Commands

```bash
./gradlew test
./gradlew run --args="--calibrate"
./gradlew run --args="--table 0.1,0.5,0.8,0.5"
./gradlew run --args="--help"
```

## Status: not yet built for real

The code was written in an environment where Maven Central was blocked, so **a full Gradle build has never run**.
The `logic/` classes and their test cases were verified with plain `javac`/`java`. The OpenCV and DJL code was only
compiled against hand-written stubs, which checks this project's own code but not the real library APIs.

Most likely things to fix on the first real build/run:

- **DJL model URL** `djl://ai.djl.onnxruntime/yolov8n` in `CatDetector.DEFAULT_MODEL`: check it exists in the
  ONNX Runtime model zoo for the DJL version used. Fallback: export `yolov8n.onnx` with ultralytics and load it from
  a local path (then a COCO synset file is needed, e.g. via `optArgument("synsetFileName", ...)`).
- **YoloV8 translator arguments** (`width`, `height`, `resize`, `toTensor`, `applyRatio`, `threshold`): names are from
  DJL examples; verify against the installed version.
- **Box coordinates:** `CatDetector.normalize` guesses pixel vs normalized output (values > 1.5 mean pixels).
  Confirm which one the translator returns and simplify.
- **`ImageFactory.getInstance().fromImage(Mat)`** relies on the `ai.djl.opencv` extension being picked as the image
  factory. If it falls back to the BufferedImage factory, use `new ai.djl.opencv.OpenCVImageFactory()` explicitly.
- **Versions:** DJL BOM 0.33.0, `org.openpnp:opencv:4.9.0-0`, JUnit 5.11.4. Bump them if newer ones are out;
  `ai.djl.opencv` may pull a different openpnp version (Gradle picks the highest).
- **Camera index:** on laptops the built-in camera is often 0, so the USB one may be `--camera 1`.

## Possible next steps

- Get the first real build and run working (see above).
- A notification when the cat arrives (desktop toast, phone push, sound).
- An optional preview window that draws the table area and detection boxes, to make calibration easier.
- Interactive calibration: click the table corners on the calibration image instead of typing fractions.
