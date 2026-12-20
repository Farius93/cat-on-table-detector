package com.catdetector.detection;

import ai.djl.ModelException;
import ai.djl.inference.Predictor;
import ai.djl.modality.cv.Image;
import ai.djl.modality.cv.ImageFactory;
import ai.djl.modality.cv.output.DetectedObjects;
import ai.djl.modality.cv.output.Rectangle;
import ai.djl.modality.cv.translator.YoloV8TranslatorFactory;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.training.util.ProgressBar;
import ai.djl.translate.TranslateException;
import com.catdetector.logic.Box;
import org.opencv.core.Mat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Finds cats in a frame using a YOLOv8 model pre-trained on COCO ("cat" is one of its 80 classes).
 * The default model is downloaded from the DJL model zoo on first run and cached in ~/.djl.ai.
 */
public final class CatDetector implements AutoCloseable {

    public static final String DEFAULT_MODEL = "djl://ai.djl.onnxruntime/yolov8n";

    private final ZooModel<Image, DetectedObjects> model;
    private final Predictor<Image, DetectedObjects> predictor;
    private final double minConfidence;

    public CatDetector(String modelUrl, double minConfidence) throws ModelException, IOException {
        this.minConfidence = minConfidence;
        Criteria<Image, DetectedObjects> criteria = Criteria.builder()
                .setTypes(Image.class, DetectedObjects.class)
                .optModelUrls(modelUrl)
                .optEngine("OnnxRuntime")
                .optTranslatorFactory(new YoloV8TranslatorFactory())
                .optArgument("width", 640)
                .optArgument("height", 640)
                .optArgument("resize", true)
                .optArgument("toTensor", true)
                .optArgument("applyRatio", true)
                .optArgument("threshold", (float) minConfidence)
                .optProgress(new ProgressBar())
                .build();
        this.model = criteria.loadModel();
        this.predictor = model.newPredictor();
    }

    /**
     * @param frame BGR frame from the webcam
     * @return boxes of detected cats, in normalized coordinates (0..1)
     */
    public List<Box> findCats(Mat frame) throws TranslateException {
        Image image = ImageFactory.getInstance().fromImage(frame);
        DetectedObjects result = predictor.predict(image);

        List<Box> cats = new ArrayList<>();
        List<DetectedObjects.DetectedObject> items = result.items();
        for (DetectedObjects.DetectedObject item : items) {
            if (!"cat".equalsIgnoreCase(item.getClassName().trim()) || item.getProbability() < minConfidence) {
                continue;
            }
            cats.add(normalize(item.getBoundingBox().getBounds(), image.getWidth(), image.getHeight()));
        }
        return cats;
    }

    /** Translators return either pixel or normalized coordinates depending on settings; accept both. */
    private static Box normalize(Rectangle r, int imageWidth, int imageHeight) {
        double x = r.getX();
        double y = r.getY();
        double w = r.getWidth();
        double h = r.getHeight();
        if (x + w > 1.5 || y + h > 1.5) {
            x /= imageWidth;
            w /= imageWidth;
            y /= imageHeight;
            h /= imageHeight;
        }
        double cx = clamp(x);
        double cy = clamp(y);
        return new Box(cx, cy, clamp(x + w) - cx, clamp(y + h) - cy);
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    @Override
    public void close() {
        predictor.close();
        model.close();
    }
}
