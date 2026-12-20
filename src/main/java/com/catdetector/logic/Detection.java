package com.catdetector.logic;

/**
 * A detected object: its box in normalized coordinates and the model's confidence (0..1).
 */
public record Detection(Box box, double confidence) {
}
