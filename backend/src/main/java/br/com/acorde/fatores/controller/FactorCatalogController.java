package br.com.acorde.fatores.controller;

import br.com.acorde.fatores.dto.FactorImportRequest;
import br.com.acorde.fatores.service.FactorCatalogService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/factors/manage")
public class FactorCatalogController {
    private final FactorCatalogService catalog;

    public FactorCatalogController(FactorCatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/access")
    public Map<String, Boolean> access(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("canManage", catalog.canManage(jwt));
    }

    @GetMapping
    public FactorCatalogService.CatalogPage list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String status, @RequestParam(defaultValue = "0") int offset) {
        return catalog.list(jwt, status, offset);
    }

    @PostMapping("/imports")
    public FactorCatalogService.ImportResult importDrafts(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody FactorImportRequest request) {
        return catalog.importDrafts(jwt, request);
    }

    @PostMapping("/{id}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void approve(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                        @Valid @RequestBody CatalogDecision decision) {
        catalog.approve(jwt, id, decision.reference().trim());
    }

    @PostMapping("/{id}/retire")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retire(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                       @Valid @RequestBody CatalogDecision decision) {
        catalog.retire(jwt, id, decision.reference().trim());
    }

    public record CatalogDecision(@NotBlank @Size(max = 250) String reference) {}
}
