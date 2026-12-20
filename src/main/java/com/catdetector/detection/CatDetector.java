package com.catdetector.detection;

import ai.djl.ModelException;
import ai.djl.inference.Predictor;
import ai.djl.ndarray.NDArray;
import ai.djl.ndarray.NDList;
import ai.djl.ndarray.types.Shape;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.training.util.ProgressBar;
import ai.djl.translate.NoBatchifyTranslator;
import ai.djl.translate.TranslateException;
import ai.djl.translate.TranslatorContext;
import com.catdetector.logic.CropWindow;
import com.catdetector.logic.Detection;
import com.catdetector.logic.TableRegion;
import com.catdetector.logic.YoloDecoder;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Rect;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Finds cats in a frame using a YOLOv8 model pre-trained on COCO ("cat" is one of its 80 classes).
 * The default model is downloaded from the DJL model zoo on first run and cached in ~/.djl.ai.
 * <p>
 * Pre- and post-processing are done with OpenCV and plain Java: the ONNX Runtime engine only runs the model and
 * does not support DJL's image operations (resize, toTensor) without a second engine such as PyTorch.
 */
public final class CatDetector implements AutoCloseable {

    public static final String DEFAULT_MODEL = "djl://ai.djl.onnxruntime/yolov8n";

    private static final int INPUT_SIZE = 640;

    private final ZooModel<Mat, Cats> model;
    private final Predictor<Mat, Cats> predictor;
    private final TableRegion table;

    /**
     * @param table the detector only looks at a window around this area, so a cat on a small or distant table is
     *              large enough for the model; pass {@link TableRegion#wholeImage()} to use the whole frame
     */
    public CatDetector(String modelUrl, double minConfidence, TableRegion table) throws ModelException, IOException {
        this.table = table;
        Criteria<Mat, Cats> criteria = Criteria.builder()
                .setTypes(Mat.class, Cats.class)
                .optModelUrls(modelUrl)
                .optEngine("OnnxRuntime")
                .optTranslator(new YoloTranslator(minConfidence))
                .optProgress(new ProgressBar())
                .build();
        this.model = criteria.loadModel();
        this.predictor = model.newPredictor();
    }

    /**
     * @param frame BGR frame from the webcam
     * @return cats detected in the window around the table, with boxes in normalized coordinates (0..1) of the
     * whole frame, highest confidence first
     */
    public List<Detection> findCats(Mat frame) throws TranslateException {
        int w = frame.width();
        int h = frame.height();
        CropWindow window = CropWindow.around(table, w, h);
        if (window.isWhole(w, h)) {
            return predictor.predict(frame).detections();
        }
        Mat crop = frame.submat(new Rect(window.x(), window.y(), window.width(), window.height()));
        try {
            return predictor.predict(crop).detections().stream()
                    .map(d -> new Detection(window.toFrame(d.box(), w, h), d.confidence()))
                    .toList();
        } finally {
            crop.release();
        }
    }

    @Override
    public void close() {
        predictor.close();
        model.close();
    }

    /** Translator output; a named type because Criteria needs a class for the output. */
    record Cats(List<Detection> detections) {
    }

    private record YoloTranslator(double minConfidence) implements NoBatchifyTranslator<Mat, Cats> {

        @Override
        public NDList processInput(TranslatorContext ctx, Mat frame) {
            // Stretch to the square input (no letterbox), so normalized output coordinates map 1:1 to the frame.
            Mat resized = new Mat();
            Imgproc.resize(frame, resized, new Size(INPUT_SIZE, INPUT_SIZE));
            Imgproc.cvtColor(resized, resized, Imgproc.COLOR_BGR2RGB);
            resized.convertTo(resized, CvType.CV_32FC3, 1.0 / 255);

            List<Mat> channels = new ArrayList<>(3);
            Core.split(resized, channels);
            int plane = INPUT_SIZE * INPUT_SIZE;
            float[] chw = new float[3 * plane];
            float[] buf = new float[plane];
            for (int c = 0; c < 3; c++) {
                channels.get(c).get(0, 0, buf);
                System.arraycopy(buf, 0, chw, c * plane, plane);
                channels.get(c).release();
            }
            resized.release();

            NDArray input = ctx.getNDManager().create(FloatBuffer.wrap(chw), new Shape(1, 3, INPUT_SIZE, INPUT_SIZE));
            return new NDList(input);
        }

        @Override
        public Cats processOutput(TranslatorContext ctx, NDList list) {
            NDArray output = list.get(0);
            Shape shape = output.getShape();
            if (shape.dimension() != 3 || shape.get(0) != 1) {
                throw new IllegalStateException("Unexpected YOLOv8 output shape " + shape + ", expected [1, 84, N]");
            }
            int attributes = (int) shape.get(1);
            int candidates = (int) shape.get(2);
            return new Cats(YoloDecoder.decode(output.toFloatArray(), attributes, candidates,
                    YoloDecoder.COCO_CAT, minConfidence, INPUT_SIZE));
        }
    }
}
