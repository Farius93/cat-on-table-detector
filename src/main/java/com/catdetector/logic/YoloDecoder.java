package com.catdetector.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Decodes raw YOLOv8 output into boxes of one class, with non-maximum suppression.
 * <p>
 * YOLOv8 output has shape {@code [1, 4 + classes, candidates]}, laid out attribute-major: for candidate {@code i},
 * attribute {@code a} is at {@code a * candidates + i}. Attributes 0..3 are center x, center y, width and height in
 * input pixels; the rest are per-class scores in 0..1.
 */
public final class YoloDecoder {

    /** Index of "cat" among the 80 COCO classes. */
    public static final int COCO_CAT = 15;

    private static final double NMS_IOU = 0.45;

    private YoloDecoder() {
    }

    /**
     * @param output        flat model output
     * @param attributes    4 + number of classes (84 for COCO)
     * @param candidates    number of candidate boxes (8400 for a 640x640 input)
     * @param classIndex    class to keep
     * @param minConfidence minimum class score
     * @param inputSize     model input width/height in pixels, used to normalize coordinates
     * @return boxes in normalized coordinates (0..1), highest score first
     */
    public static List<Box> decode(float[] output, int attributes, int candidates, int classIndex,
                                   double minConfidence, int inputSize) {
        if (output.length != attributes * candidates) {
            throw new IllegalArgumentException("output has " + output.length + " values, expected "
                    + attributes + " x " + candidates);
        }
        int scoreRow = 4 + classIndex;
        if (scoreRow >= attributes) {
            throw new IllegalArgumentException("class " + classIndex + " not in output with " + attributes + " attributes");
        }

        List<Scored> found = new ArrayList<>();
        for (int i = 0; i < candidates; i++) {
            float score = output[scoreRow * candidates + i];
            if (score < minConfidence) {
                continue;
            }
            double cx = output[i] / inputSize;
            double cy = output[candidates + i] / inputSize;
            double w = output[2 * candidates + i] / inputSize;
            double h = output[3 * candidates + i] / inputSize;
            double x1 = clamp(cx - w / 2);
            double y1 = clamp(cy - h / 2);
            double x2 = clamp(cx + w / 2);
            double y2 = clamp(cy + h / 2);
            found.add(new Scored(new Box(x1, y1, x2 - x1, y2 - y1), score));
        }

        found.sort(Comparator.comparingDouble(Scored::score).reversed());
        List<Box> kept = new ArrayList<>();
        for (Scored candidate : found) {
            boolean overlaps = kept.stream().anyMatch(k -> iou(k, candidate.box()) > NMS_IOU);
            if (!overlaps) {
                kept.add(candidate.box());
            }
        }
        return kept;
    }

    static double iou(Box a, Box b) {
        double ix = Math.max(0, Math.min(a.x() + a.width(), b.x() + b.width()) - Math.max(a.x(), b.x()));
        double iy = Math.max(0, Math.min(a.y() + a.height(), b.y() + b.height()) - Math.max(a.y(), b.y()));
        double intersection = ix * iy;
        double union = a.width() * a.height() + b.width() * b.height() - intersection;
        return union <= 0 ? 0 : intersection / union;
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private record Scored(Box box, double score) {
    }
}
