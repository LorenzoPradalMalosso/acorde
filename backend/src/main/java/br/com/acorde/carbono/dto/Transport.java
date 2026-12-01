package br.com.acorde.carbono.dto;

import java.util.Locale;
import java.util.Set;

public final class Transport {
    private static final Set<String> MODES = Set.of("A_PE", "BICICLETA", "CARRO", "MOTO", "ONIBUS", "METRO", "TREM");
    private static final Set<String> FUELS = Set.of("GASOLINA", "ETANOL", "DIESEL", "BIODIESEL", "GNV", "ELETRICO", "HIDROGENIO");

    private Transport() {}

    public static String code(String value) {
        return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    public static boolean isMode(String mode) {
        return mode != null && MODES.contains(mode);
    }

    public static boolean isFuel(String fuel) {
        return fuel != null && FUELS.contains(fuel);
    }

    public static boolean isHumanPowered(String mode) {
        return "A_PE".equals(mode) || "BICICLETA".equals(mode);
    }

    public static boolean supportsOccupancyAllocation(String mode) {
        return "CARRO".equals(mode) || "MOTO".equals(mode);
    }
}
