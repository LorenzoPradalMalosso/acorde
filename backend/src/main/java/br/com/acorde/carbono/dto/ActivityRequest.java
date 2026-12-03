package br.com.acorde.carbono.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ActivityRequest(
        @NotNull UUID idempotencyKey,
        @NotNull LocalDate periodStart,
        @NotNull LocalDate periodEnd,
        @NotBlank @Size(max = 160) String region,
        @DecimalMin(value = "0.000001") @Digits(integer = 14, fraction = 6) BigDecimal consumptionKwh,
        @Size(max = 40) String mode,
        @DecimalMin(value = "0.000001") @Digits(integer = 14, fraction = 6) BigDecimal roundTripDistanceKm,
        @DecimalMin(value = "0.0001") @Digits(integer = 8, fraction = 4) BigDecimal commutingDays,
        @DecimalMin(value = "1") @Digits(integer = 8, fraction = 4) BigDecimal occupancy,
        @Size(max = 40) String fuel,
        UUID factorId) {}
