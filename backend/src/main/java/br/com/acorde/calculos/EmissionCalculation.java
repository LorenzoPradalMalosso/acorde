package br.com.acorde.calculos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record EmissionCalculation(Map<String, Object> factor, BigDecimal appliedQuantity,
                                  BigDecimal result, String reason) {
    public static EmissionCalculation evaluate(List<Map<String, Object>> catalog, String region, String mode,
                                               String fuel, BigDecimal occupancy, BigDecimal quantity,
                                               LocalDate start, LocalDate end) {
        String source = mode == null ? "rede elétrica " + region : "modalidade " + mode + " na região " + region;
        if (catalog.isEmpty()) {
            String required = mode == null ? "escopo 2 em kWh" : "escopo 3 em passageiro-km ou veículo-km";
            return pending("Nenhum fator disponível de " + required + " para " + source + ".");
        }
        var covered = catalog.stream().filter(factor -> covers(factor, start, end)).toList();
        if (covered.isEmpty()) {
            return pending("Nenhum fator aprovado para " + source + " cobre todo o período " + start + " a " + end + ".");
        }
        var matchingFuel = covered.stream()
                .filter(factor -> Objects.equals(fuel, factor.get("combustivel"))).toList();
        if (matchingFuel.isEmpty()) {
            return pending(fuel == null
                    ? "Informe o combustível ou a fonte de propulsão. Só há fatores específicos para " + source + " nesse período."
                    : "Nenhum fator aprovado para o combustível ou propulsão " + fuel + " em " + source + " nesse período.");
        }
        var regional = matchingFuel.stream().filter(factor -> region.equals(factor.get("regiao"))).toList();
        var applicable = regional.isEmpty() ? matchingFuel : regional;
        var passenger = applicable.stream().filter(factor -> "passageiro-km".equals(factor.get("unidade_atividade"))).toList();
        var preferred = passenger.isEmpty() ? applicable : passenger;
        if (preferred.size() != 1) {
            return pending("Há mais de um fator aprovado aplicável para " + source + " nesse período. O catálogo precisa ser revisado.");
        }
        Map<String, Object> factor = preferred.getFirst();
        BigDecimal applied = quantity;
        if ("veiculo-km".equals(factor.get("unidade_atividade"))) {
            if (occupancy == null) {
                return pending("Informe a ocupação, incluindo o condutor, para aplicar o fator por veículo-km.");
            }
            applied = quantity.divide(occupancy, 12, RoundingMode.HALF_UP);
            if (applied.signum() == 0) {
                return pending("A distância atribuída ao passageiro é menor que a precisão do cálculo.");
            }
        }
        BigDecimal value = (BigDecimal) factor.get("valor");
        return new EmissionCalculation(factor, applied, applied.multiply(value).setScale(8, RoundingMode.HALF_UP), null);
    }

    public String state() {
        return factor == null ? "PENDENTE" : "VALIDA";
    }

    private static boolean covers(Map<String, Object> factor, LocalDate start, LocalDate end) {
        Date from = (Date) factor.get("valido_desde");
        Date until = (Date) factor.get("valido_ate");
        return !from.toLocalDate().isAfter(start) && (until == null || !until.toLocalDate().isBefore(end));
    }

    private static EmissionCalculation pending(String reason) {
        return new EmissionCalculation(null, null, null, reason);
    }
}
