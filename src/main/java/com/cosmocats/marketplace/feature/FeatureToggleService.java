package com.cosmocats.marketplace.feature;

import java.util.HashMap;

import org.springframework.stereotype.Service;

@Service
public class FeatureToggleService {

    private final HashMap<String, Boolean> toggles;

    public FeatureToggleService(HashMap<String, Boolean> toggles) {
        this.toggles = toggles;
    }

    public boolean isEnabled(String featureName) {
        return toggles.getOrDefault(featureName, false);
    }
}
