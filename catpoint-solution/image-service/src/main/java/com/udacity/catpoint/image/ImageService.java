package com.udacity.catpoint.image;

import java.awt.image.BufferedImage;

/**
 * Service interface for image analysis. Implementations may use real or fake
 * image recognition backends.
 */
public interface ImageService {
    /**
     * Analyzes the given image and returns true if a cat is detected.
     *
     * @param image               the image to analyze
     * @param confidenceThreshold minimum confidence required to report a cat
     * @return true if a cat is detected above the confidence threshold
     */
    boolean imageContainsCat(BufferedImage image, float confidenceThreshold);
}
