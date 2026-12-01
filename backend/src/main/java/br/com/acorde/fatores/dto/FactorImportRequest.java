package br.com.acorde.fatores.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record FactorImportRequest(
        @NotNull Integer schemaVersion,
        @NotBlank @Size(max = 100) String batch,
        @NotNull @Size(min = 1, max = 500) List<@NotNull @Valid Factor> factors) {

    public record Factor(
            @NotNull UUID id,
            @NotBlank @Size(max = 40) String category,
            @NotBlank @Size(max = 160) String region,
            @Size(max = 40) String mode,
            @Size(max = 40) String fuel,
            @NotBlank @Size(max = 60) String unit,
            @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 10) BigDecimal value,
            @NotNull LocalDate validFrom,
            @NotNull LocalDate validTo,
            @NotBlank @Size(max = 500) String source,
            @NotBlank @Size(max = 1000) String sourceUrl,
            @NotBlank @Size(max = 250) String sourceReference,
            @NotBlank @Size(max = 100) String version,
            @NotBlank @Size(max = 120) String gases,
            @NotBlank @Size(max = 120) String method,
            @NotBlank @Size(max = 4000) String assumptions) {}
}
