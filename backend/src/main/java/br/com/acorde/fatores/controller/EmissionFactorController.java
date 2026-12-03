package br.com.acorde.fatores.controller;

import br.com.acorde.carbono.dto.Transport;
import br.com.acorde.fatores.repository.FactorRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/factors")
public class EmissionFactorController {
    private final FactorRepository factors;
    public EmissionFactorController(FactorRepository factors) { this.factors = factors; }

    @GetMapping
    @PreAuthorize("hasAnyRole('GESTOR', 'COLABORADOR')")
    public List<Map<String, Object>> list(@RequestParam String category, @RequestParam String region,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        String regionCode = Transport.code(region);
        return regionCode == null || "*".equals(regionCode) ? List.of()
                : factors.list(category, regionCode, date);
    }

    @GetMapping("/energy-choices")
    @PreAuthorize("hasRole('GESTOR')")
    public List<Map<String, Object>> energyChoices(@RequestParam String region,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        String code = Transport.code(region);
        if (code == null || code.equals("*") || end.isBefore(start)) return List.of();
        return factors.energyChoices(code, start, end);
    }

    @GetMapping("/catalog")
    @PreAuthorize("hasRole('GESTOR')")
    public List<Map<String, Object>> catalog() { return factors.allFactors(); }

    @GetMapping("/energy-regions")
    @PreAuthorize("hasRole('GESTOR')")
    public List<String> energyRegions() { return factors.energyRegions(); }
}
