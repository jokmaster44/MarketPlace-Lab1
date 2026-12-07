package com.cosmocats.marketplace.feature;

import java.util.HashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@Configuration
@EnableAspectJAutoProxy
public class FeatureToggleConfiguration {

    @Bean
    public HashMap<String, Boolean> featureToggles(
            @Value("${feature.cosmoCats.enabled}") boolean cosmoCatsEnabled,
            @Value("${feature.kittyProducts.enabled}") boolean kittyProductsEnabled) {
        HashMap<String, Boolean> toggles = new HashMap<>();
        toggles.put("feature.cosmoCats.enabled", cosmoCatsEnabled);
        toggles.put("feature.kittyProducts.enabled", kittyProductsEnabled);
        return toggles;
    }
}
