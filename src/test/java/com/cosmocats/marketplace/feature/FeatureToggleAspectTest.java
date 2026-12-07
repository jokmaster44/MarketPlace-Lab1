package com.cosmocats.marketplace.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.cosmocats.marketplace.service.CosmoCatService;

class FeatureToggleAspectTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(FeatureToggleConfiguration.class, FeatureToggleService.class,
                    FeatureToggleAspect.class, CosmoCatService.class)
            .withPropertyValues("feature.kittyProducts.enabled=false");

    // Test case: The service returns cats when the feature is enabled.
    @Test
    void test_getCosmoCats_returnsCats_whenFeatureIsEnabled() {
        contextRunner.withPropertyValues("feature.cosmoCats.enabled=true").run(context -> {
            List<String> cats = context.getBean(CosmoCatService.class).getCosmoCats();
            assertEquals(List.of("Cosmo Cat"), cats, "Enabled feature should return the cats");
        });
    }

    // Test case: The aspect rejects a service call when the feature is disabled.
    @Test
    void test_getCosmoCats_throwsException_whenFeatureIsDisabled() {
        contextRunner.withPropertyValues("feature.cosmoCats.enabled=false").run(context -> {
            FeatureNotAvailableException exception = assertThrows(FeatureNotAvailableException.class,
                    () -> context.getBean(CosmoCatService.class).getCosmoCats(),
                    "Disabled feature should block the service call");
            assertEquals("Feature is not available: feature.cosmoCats.enabled", exception.getMessage(),
                    "Error should name the disabled feature");
        });
    }
}
