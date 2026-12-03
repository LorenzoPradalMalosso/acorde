package br.com.acorde.metas.controller;

import br.com.acorde.metas.dto.CreateGoalRequest;
import br.com.acorde.metas.dto.GoalResponse;
import br.com.acorde.metas.dto.UpdateGoalStateRequest;
import br.com.acorde.metas.service.GoalService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/goals")
public class GoalController {
    private final GoalService goals;

    public GoalController(GoalService goals) { this.goals = goals; }

    @GetMapping
    @PreAuthorize("hasRole('GESTOR')")
    public List<GoalResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return goals.list(UUID.fromString(jwt.getClaimAsString("organization_id")));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('GESTOR')")
    public GoalResponse create(@Valid @RequestBody CreateGoalRequest request, @AuthenticationPrincipal Jwt jwt) {
        return goals.create(UUID.fromString(jwt.getClaimAsString("organization_id")), request);
    }

    @PutMapping("/{goalId}")
    @PreAuthorize("hasRole('GESTOR')")
    public GoalResponse update(@PathVariable UUID goalId, @Valid @RequestBody CreateGoalRequest request, @AuthenticationPrincipal Jwt jwt) {
        return goals.update(goalId, UUID.fromString(jwt.getClaimAsString("organization_id")), request);
    }

    @DeleteMapping("/{goalId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('GESTOR')")
    public void delete(@PathVariable UUID goalId, @AuthenticationPrincipal Jwt jwt) {
        goals.delete(goalId, UUID.fromString(jwt.getClaimAsString("organization_id")));
    }

    @PatchMapping("/{goalId}/state")
    @PreAuthorize("hasRole('GESTOR')")
    public GoalResponse updateState(@PathVariable UUID goalId,
                                    @Valid @RequestBody UpdateGoalStateRequest request,
                                    @AuthenticationPrincipal Jwt jwt) {
        return goals.updateState(goalId, UUID.fromString(jwt.getClaimAsString("organization_id")), request.state());
    }
}
