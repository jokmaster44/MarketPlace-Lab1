package com.cosmocats.marketplace.feature;

public class FeatureNotAvailableException extends RuntimeException {

    public FeatureNotAvailableException(String featureName) {
        super("Feature is not available: " + featureName);
    }
}
