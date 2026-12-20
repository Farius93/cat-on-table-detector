# Cat on table detector

Watches a USB webcam and tells you when a cat is on the table.

It grabs a frame about once a second, runs a pre-trained **YOLOv8n** model (COCO dataset, which already
knows "cat") on the CPU, and checks whether the bottom of the cat's box, where its paws are, is inside
the table area you configure. The model only looks at a window around the table area, so a cat on a
distant table is still big enough for it to see. A cat has to be seen in several frames in a row before it counts, so one
bad frame doesn't trigger a false alarm.

## Requirements

- JDK 21
- A webcam
- Internet on first run: the model (about 12 MB) downloads from the DJL model zoo and is cached in `~/.djl.ai`

No GPU needed.

## Stack

| Part | Library |
|---|---|
| Webcam capture | OpenCV (`org.openpnp:opencv`, native libs bundled) |
| Object detection | [DJL](https://djl.ai) + ONNX Runtime, YOLOv8n from the DJL model zoo |
| Build | Gradle (wrapper included) |

## Usage

1. **Calibrate the table area.** Save one frame from the camera:

   ```bash
   ./gradlew run --args="--calibrate"
   ```

   `calibration.jpg` has a grid every 0.1 of the image size. Read the table top off it as fractions:
   x, y, width, height, measured from the top-left. For example, a table covering the bottom half and leaving
   10% margins on each side is `0.1,0.5,0.8,0.5`.

   Check your numbers by running calibration again with them. The table area is drawn in green:

   ```bash
   ./gradlew run --args="--calibrate --table 0.1,0.5,0.8,0.5"
   ```

2. **Run it:**

   ```bash
   ./gradlew run --args="--table 0.1,0.5,0.8,0.5"
   ```

   Output:

   ```
   [2026-12-20 21:03:12] Watching camera 0, table area TableRegion[x=0.1, y=0.5, width=0.8, height=0.5]. Ctrl+C to stop.
   [2026-12-20 21:07:45] CAT ON THE TABLE! (saved snapshots/cat-20261220-210745.jpg)
   [2026-12-20 21:08:02] Table is clear again.
   ```

On Windows use `gradlew.bat` instead of `./gradlew`.

### Options

| Option | Default | Meaning |
|---|---|---|
| `--camera <index>` | `0` | Camera device index. Try `1` if a laptop's built-in camera is picked first |
| `--table x,y,w,h` | whole image | Table area as fractions 0..1 |
| `--interval-ms <ms>` | `1000` | Time between checks |
| `--confidence <0..1>` | `0.45` | Minimum detection confidence |
| `--frames <n>` | `3` | Consecutive frames needed to change state |
| `--model <url>` | `djl://ai.djl.onnxruntime/yolov8n` | DJL model URL |
| `--snapshot-dir <dir>` | `snapshots` | Where pictures of the cat are saved |
| `--log-file <file>` | `cat-events.log` | Where cat arrived/left events are appended |
| `--no-notify` | | No desktop notification and sound when the cat arrives |
| `--debug` | | Print every cat seen in each frame, with confidence and paw position, also off the table (within the window around it) |
| `--calibrate` | | Save one frame with a 0.1 grid (and the `--table` area, if given) to `calibration.jpg` and exit |

## Tips

- An angled or side view of the table works better than looking straight down.
- Detection gets worse in low light. A lamp near the table helps at night.
- If a cat is missed, lower `--confidence` to around `0.3`; `--debug` shows the scores it gets. If you get false alarms, raise it or raise `--frames`.

## Project layout

```
src/main/java/com/catdetector/
  App.java                 main loop
  Config.java              command-line options
  EventLog.java            event log file
  camera/Webcam.java       OpenCV frame grabbing
  camera/CalibrationOverlay.java   grid and table area on calibration.jpg
  detection/CatDetector.java   YOLOv8 via DJL, returns cat boxes
  notify/Notifier.java     desktop notification and sound
  logic/CropWindow.java    the window around the table that the model looks at
  logic/TableRegion.java   "is the cat on the table" check
  logic/Debouncer.java     ignores single-frame glitches
```

## Tests

```bash
./gradlew test
```
