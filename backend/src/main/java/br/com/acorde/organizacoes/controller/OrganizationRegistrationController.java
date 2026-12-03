package br.com.acorde.organizacoes.controller;

import br.com.acorde.organizacoes.dto.RegisterOrganizationRequest;
import br.com.acorde.organizacoes.service.OrganizationMembershipService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organizations")
public class OrganizationRegistrationController {
    private final OrganizationMembershipService membershipService;

    public OrganizationRegistrationController(OrganizationMembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody RegisterOrganizationRequest request) {
        membershipService.registerOrganization(request);
    }
}
