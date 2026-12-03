package br.com.acorde.organizacoes.controller;

import br.com.acorde.organizacoes.dto.ChangeMemberRoleRequest;
import br.com.acorde.organizacoes.dto.CreateMemberRequest;
import br.com.acorde.organizacoes.dto.MemberResponse;
import br.com.acorde.organizacoes.dto.UpdateMemberRequest;
import br.com.acorde.organizacoes.service.OrganizationMembershipService;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organizations/{organizationId}/members")
public class OrganizationMembershipController {
    private final OrganizationMembershipService membershipService;

    public OrganizationMembershipController(OrganizationMembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @GetMapping
    @PreAuthorize("hasRole('GESTOR')")
    public List<MemberResponse> list(@PathVariable UUID organizationId, @AuthenticationPrincipal Jwt jwt) {
        return membershipService.listMembers(organizationId, jwt);
    }

    @PostMapping
    @PreAuthorize("hasRole('GESTOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse create(@PathVariable UUID organizationId, @Valid @RequestBody CreateMemberRequest request,
                                 @AuthenticationPrincipal Jwt jwt) {
        return membershipService.createMember(organizationId, request, jwt);
    }

    @PutMapping("/{memberId}")
    @PreAuthorize("hasRole('GESTOR')")
    public MemberResponse update(@PathVariable UUID organizationId, @PathVariable UUID memberId,
                                 @Valid @RequestBody UpdateMemberRequest request, @AuthenticationPrincipal Jwt jwt) {
        return membershipService.updateMember(organizationId, memberId, request, jwt);
    }

    @DeleteMapping("/{memberId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('GESTOR')")
    public void delete(@PathVariable UUID organizationId, @PathVariable UUID memberId, @AuthenticationPrincipal Jwt jwt) {
        membershipService.deleteMember(organizationId, memberId, jwt);
    }

    @PatchMapping("/{memberId}/role")
    @PreAuthorize("hasRole('GESTOR')")
    public MemberResponse changeRole(@PathVariable UUID organizationId, @PathVariable UUID memberId,
                                    @Valid @RequestBody ChangeMemberRoleRequest request,
                                    @AuthenticationPrincipal Jwt jwt) {
        return membershipService.changeRole(organizationId, memberId, request, jwt);
    }
}
