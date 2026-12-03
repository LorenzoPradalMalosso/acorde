package br.com.acorde.organizacoes.service;

import br.com.acorde.auth.repository.AuthenticationSessionRepository;
import br.com.acorde.organizacoes.dto.ChangeMemberRoleRequest;
import br.com.acorde.organizacoes.dto.CreateMemberRequest;
import br.com.acorde.organizacoes.dto.MemberResponse;
import br.com.acorde.organizacoes.dto.RegisterOrganizationRequest;
import br.com.acorde.organizacoes.dto.UpdateMemberRequest;
import br.com.acorde.organizacoes.model.MemberRole;
import br.com.acorde.organizacoes.model.Organization;
import br.com.acorde.organizacoes.model.OrganizationMember;
import br.com.acorde.organizacoes.repository.OrganizationMemberRepository;
import br.com.acorde.organizacoes.repository.OrganizationRepository;
import br.com.acorde.organizacoes.repository.UserAccountRepository;
import br.com.acorde.platform.errors.ApiException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrganizationMembershipService {
    private final OrganizationMemberRepository members;
    private final OrganizationRepository organizations;
    private final UserAccountRepository users;
    private final AuthenticationSessionRepository sessions;
    private final PasswordEncoder passwordEncoder;

    public OrganizationMembershipService(OrganizationMemberRepository members,
                                         OrganizationRepository organizations,
                                         UserAccountRepository users,
                                         AuthenticationSessionRepository sessions,
                                         PasswordEncoder passwordEncoder) {
        this.members = members;
        this.organizations = organizations;
        this.users = users;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(UUID organizationId, Jwt actor) {
        requireOwnOrganization(organizationId, actor);
        return members.findAllByOrganization_IdAndActiveTrueOrderByJoinedAtAsc(organizationId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public void registerOrganization(RegisterOrganizationRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_password", "A senha deve ter até 72 bytes em UTF-8");
        }
        UUID userId = UUID.randomUUID();
        String hash = passwordEncoder.encode(request.password());
        if (users.insertIfEmailAvailable(userId, request.managerName(), request.email(), hash) == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "email_unavailable", "Este e-mail não está disponível para cadastro");
        }
        Organization organization = organizations.save(new Organization(UUID.randomUUID(), request.organizationName()));
        members.save(new OrganizationMember(UUID.randomUUID(), organization, users.getReferenceById(userId),
                MemberRole.GESTOR, true));
    }

    @Transactional
    public MemberResponse createMember(UUID organizationId, CreateMemberRequest request, Jwt actor) {
        requireOwnOrganization(organizationId, actor);
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_password",
                    "A senha inicial deve ter até 72 bytes em UTF-8");
        }
        String passwordHash = passwordEncoder.encode(request.password());
        Organization organization = organizations.findByIdForUpdate(organizationId)
                .orElseThrow(OrganizationMembershipService::notFound);
        if (sessions.countActiveSession(UUID.fromString(actor.getId()), organizationId,
                UUID.fromString(actor.getClaimAsString("member_id")), UUID.fromString(actor.getSubject()),
                MemberRole.GESTOR, Instant.now()) != 1) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "unauthorized", "Autenticação necessária ou inválida");
        }

        UUID userId = UUID.randomUUID();
        if (users.insertIfEmailAvailable(userId, request.name(), request.email(), passwordHash) == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "email_unavailable", "Este e-mail não está disponível para cadastro");
        }
        OrganizationMember member = members.save(new OrganizationMember(UUID.randomUUID(), organization,
                users.getReferenceById(userId), request.role(), true));
        return toResponse(member);
    }

    @Transactional
    public MemberResponse changeRole(UUID organizationId, UUID memberId,
                                     ChangeMemberRoleRequest request, Jwt actor) {
        requireOwnOrganization(organizationId, actor);
        UUID actorMemberId = UUID.fromString(actor.getClaimAsString("member_id"));
        if (actorMemberId.equals(memberId)) {
            throw new ApiException(HttpStatus.CONFLICT, "self_role_change_not_allowed",
                    "Outro gestor deve alterar o seu próprio papel");
        }
        organizations.findByIdForUpdate(organizationId).orElseThrow(OrganizationMembershipService::notFound);
        OrganizationMember target = members.findByIdAndOrganization_IdAndActiveTrue(memberId, organizationId)
                .orElseThrow(OrganizationMembershipService::notFound);
        if (target.getRole() == MemberRole.GESTOR && request.role() == MemberRole.COLABORADOR
                && members.countByOrganization_IdAndRoleAndActiveTrue(organizationId, MemberRole.GESTOR) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "last_manager_required",
                    "A organização deve manter pelo menos um gestor ativo");
        }
        target.changeRole(request.role());
        sessions.revokeAllForMember(target.getId(), Instant.now());
        return toResponse(target);
    }

    @Transactional
    public MemberResponse updateMember(UUID organizationId, UUID memberId, UpdateMemberRequest request, Jwt actor) {
        requireOwnOrganization(organizationId, actor);
        organizations.findByIdForUpdate(organizationId).orElseThrow(OrganizationMembershipService::notFound);
        OrganizationMember target = members.findByIdAndOrganization_IdAndActiveTrue(memberId, organizationId)
                .orElseThrow(OrganizationMembershipService::notFound);
        var user = target.getUser();
        boolean contactChanged = !user.getName().equals(request.name()) || !user.getEmail().equals(request.email());
        if (contactChanged && members.findAllByUser_IdAndActiveTrueOrderByJoinedAtAsc(user.getId()).size() > 1) {
            throw new ApiException(HttpStatus.CONFLICT, "shared_account", "O cadastro pertence a mais de uma organização e não pode ser editado aqui");
        }
        if (target.getRole() != request.role()) changeRole(organizationId, memberId, new ChangeMemberRoleRequest(request.role()), actor);
        user.updateContact(request.name(), request.email());
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "email_unavailable", "Este e-mail não está disponível para cadastro");
        }
        return toResponse(target);
    }

    @Transactional
    public void deleteMember(UUID organizationId, UUID memberId, Jwt actor) {
        requireOwnOrganization(organizationId, actor);
        if (UUID.fromString(actor.getClaimAsString("member_id")).equals(memberId)) {
            throw new ApiException(HttpStatus.CONFLICT, "self_removal_not_allowed", "Outro gestor deve remover o seu vínculo");
        }
        organizations.findByIdForUpdate(organizationId).orElseThrow(OrganizationMembershipService::notFound);
        OrganizationMember target = members.findByIdAndOrganization_IdAndActiveTrue(memberId, organizationId)
                .orElseThrow(OrganizationMembershipService::notFound);
        if (target.getRole() == MemberRole.GESTOR && members.countByOrganization_IdAndRoleAndActiveTrue(organizationId, MemberRole.GESTOR) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "last_manager_required", "A organização deve manter pelo menos um gestor ativo");
        }
        target.deactivate();
        sessions.revokeAllForMember(memberId, Instant.now());
    }

    private void requireOwnOrganization(UUID requestedOrganizationId, Jwt actor) {
        UUID authenticatedOrganization = UUID.fromString(actor.getClaimAsString("organization_id"));
        if (!authenticatedOrganization.equals(requestedOrganizationId)) throw notFound();
    }

    private MemberResponse toResponse(OrganizationMember member) {
        return new MemberResponse(member.getId(), member.getUser().getName(), member.getUser().getEmail(),
                member.getRole().name(), member.getJoinedAt());
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "resource_not_found", "Recurso não encontrado");
    }
}
