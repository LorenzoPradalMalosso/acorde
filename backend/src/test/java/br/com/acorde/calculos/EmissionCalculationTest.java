package br.com.acorde.calculos;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmissionCalculationTest {
    private static final LocalDate START = LocalDate.parse("2026-02-01");
    private static final LocalDate END = LocalDate.parse("2026-02-28");

    @Test
    void allocatesVehicleKilometersAndPreservesQuantityUsed() {
        var factor = factor("veiculo-km", "0.205", "GASOLINA");
        var calculation = calculate(List.of(factor), "GASOLINA", new BigDecimal("3"));
        assertEquals(new BigDecimal("33.333333333333"), calculation.appliedQuantity());
        assertEquals(new BigDecimal("6.83333333"), calculation.result());
    }

    @Test
    void passengerFactorAlreadyAllocatesOccupancy() {
        var calculation = calculate(List.of(factor("passageiro-km", "0.15", null)), null, new BigDecimal("2"));
        assertEquals(new BigDecimal("100"), calculation.appliedQuantity());
        assertEquals(new BigDecimal("15.00000000"), calculation.result());
    }

    @Test
    void requiresFuelAndOccupancyIndependently() {
        var factors = List.of(factor("veiculo-km", "0.2", "DIESEL"));
        assertTrue(calculate(factors, null, null).reason().contains("Informe o combustível"));
        assertTrue(calculate(factors, "DIESEL", null).reason().contains("Informe a ocupação"));
        var mismatch = calculate(factors, "GASOLINA", BigDecimal.ONE);
        assertTrue(mismatch.reason().contains("GASOLINA"));
        assertNull(mismatch.result());
    }

    @Test
    void doesNotApplyFactorThatCoversOnlyPartOfThePeriod() {
        var factor = factor("passageiro-km", "0.2", null);
        factor.put("valido_ate", Date.valueOf("2026-02-27"));
        var result = calculate(List.of(factor), null, null);
        assertEquals("PENDENTE", result.state());
        assertTrue(result.reason().contains("2026-02-28"));
    }

    @Test
    void preservesPhysicalZero() {
        var result = EmissionCalculation.evaluate(List.of(factor("passageiro-km", "0", null)),
                "BR-SP", "A_PE", null, null, new BigDecimal("100"), START, END);
        assertEquals("VALIDA", result.state());
        assertEquals(new BigDecimal("0.00000000"), result.result());
    }

    private static EmissionCalculation calculate(List<Map<String, Object>> factors, String fuel, BigDecimal occupancy) {
        return EmissionCalculation.evaluate(factors, "BR-SP", "CARRO", fuel, occupancy, new BigDecimal("100"), START, END);
    }

    private static Map<String, Object> factor(String unit, String value, String fuel) {
        Map<String, Object> factor = new HashMap<>();
        factor.put("unidade_atividade", unit);
        factor.put("valor", new BigDecimal(value));
        factor.put("regiao", "BR-SP");
        factor.put("combustivel", fuel);
        factor.put("valido_desde", Date.valueOf("2026-02-01"));
        factor.put("valido_ate", Date.valueOf("2026-02-28"));
        return factor;
    }
}
