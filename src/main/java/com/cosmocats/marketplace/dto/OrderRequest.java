package com.cosmocats.marketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record OrderRequest(
        @NotEmpty List<@Positive Long> productIds,
        @NotEmpty List<@NotBlank String> catNames) {
}
