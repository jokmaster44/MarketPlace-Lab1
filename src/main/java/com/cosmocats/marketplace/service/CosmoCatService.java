package com.cosmocats.marketplace.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.cosmocats.marketplace.feature.FeatureToggle;

@Service
public class CosmoCatService {

    @FeatureToggle("feature.cosmoCats.enabled")
    public List<String> getCosmoCats() {
        return List.of("Cosmo Cat");
    }
}
