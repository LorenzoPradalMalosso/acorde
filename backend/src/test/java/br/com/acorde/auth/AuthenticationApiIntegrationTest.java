package br.com.acorde.auth;

import br.com.acorde.auth.model.AuthenticationSession;
import br.com.acorde.auth.repository.AuthenticationSessionRepository;
import br.com.acorde.carbono.service.SyntheticCalculationBackfill;
import br.com.acorde.fatores.service.AcademicDemoFactors;
import br.com.acorde.organizacoes.model.MemberRole;
import br.com.acorde.organizacoes.model.Organization;
import br.com.acorde.organizacoes.model.OrganizationMember;
import br.com.acorde.organizacoes.model.UserAccount;
import br.com.acorde.organizacoes.repository.OrganizationMemberRepository;
import br.com.acorde.organizacoes.repository.OrganizationRepository;
import br.com.acorde.organizacoes.repository.UserAccountRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthenticationApiIntegrationTest {
    private static final String PASSWORD = "Acorde-Teste-2026!";
    private final UUID organizationAId = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private final UUID organizationBId = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private final UUID managerAId = UUID.fromString("10000000-0000-0000-0000-000000000001");
    private final UUID collaboratorAId = UUID.fromString("10000000-0000-0000-0000-000000000002");
    private final UUID managerBId = UUID.fromString("10000000-0000-0000-0000-000000000003");
    private final UUID collaboratorBId = UUID.fromString("10000000-0000-0000-0000-000000000004");
    private final UUID userManagerAId = UUID.fromString("20000000-0000-0000-0000-000000000001");
    private final UUID userCollaboratorAId = UUID.fromString("20000000-0000-0000-0000-000000000002");
    private final UUID userManagerBId = UUID.fromString("20000000-0000-0000-0000-000000000003");
    private final UUID userCollaboratorBId = UUID.fromString("20000000-0000-0000-0000-000000000004");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JwtEncoder jwtEncoder;
    @Autowired OrganizationRepository organizations;
    @Autowired UserAccountRepository users;
    @Autowired OrganizationMemberRepository members;
    @Autowired AuthenticationSessionRepository sessions;
    @Autowired JdbcTemplate jdbc;
    @Autowired AcademicDemoFactors academicDemo;
    @Autowired SyntheticCalculationBackfill simulationBackfill;

    @BeforeEach
    void seedIsolatedOrganizationsAndAccounts() {
        String databaseName = jdbc.queryForObject("SELECT current_database()", String.class);
        if (!"acorde_test".equals(databaseName)) {
            throw new IllegalStateException("Integration tests require the isolated PostgreSQL database named acorde_test");
        }
        jdbc.update("DELETE FROM acoes_reducao");
        jdbc.update("DELETE FROM metas_carbono");
        jdbc.update("DELETE FROM registros_emissao");
        jdbc.update("DELETE FROM dados_energia");
        jdbc.update("DELETE FROM dados_deslocamento");
        jdbc.update("DELETE FROM atividades_emissoras");
        jdbc.update("""
                DELETE FROM fatores_emissao WHERE NOT regra_operacional
                AND (status <> 'TESTE' OR fonte = 'Fixture sintética somente para teste automatizado')
                """);
        sessions.deleteAll();
        members.deleteAll();
        users.deleteAll();
        organizations.deleteAll();
        Organization orgA = organizations.save(new Organization(organizationAId, "Organização de teste A"));
        Organization orgB = organizations.save(new Organization(organizationBId, "Organização de teste B"));
        String passwordHash = passwordEncoder.encode(PASSWORD);
        UserAccount managerA = users.save(new UserAccount(userManagerAId, "Gestora A", "gestora-a@example.test", passwordHash, true));
        UserAccount collaboratorA = users.save(new UserAccount(userCollaboratorAId, "Colaborador A", "colaborador-a@example.test", passwordHash, true));
        UserAccount managerB = users.save(new UserAccount(userManagerBId, "Gestor B", "gestor-b@example.test", passwordHash, true));
        UserAccount collaboratorB = users.save(new UserAccount(userCollaboratorBId, "Colaborador B", "colaborador-b@example.test", passwordHash, true));
        members.save(new OrganizationMember(managerAId, orgA, managerA, MemberRole.GESTOR, true));
        members.save(new OrganizationMember(collaboratorAId, orgA, collaboratorA, MemberRole.COLABORADOR, true));
        members.save(new OrganizationMember(managerBId, orgB, managerB, MemberRole.GESTOR, true));
        members.save(new OrganizationMember(collaboratorBId, orgB, collaboratorB, MemberRole.COLABORADOR, true));
    }

    @Test
    void validLoginAndAuthenticatedProfile() throws Exception {
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("gestora-a@example.test"))
                .andExpect(jsonPath("$.role").value("GESTOR"))
                .andExpect(jsonPath("$.organizationId").value(organizationAId.toString()));
    }

    @Test
    void browserCookieRestoresSessionAndLogoutRevokesIt() throws Exception {
        String body = loginJson("gestora-a@example.test", PASSWORD, organizationAId);
        mvc.perform(post("/api/auth/web/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        var loginResponse = mvc.perform(post("/api/auth/web/login").header("X-Acorde-Request", "1")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").doesNotExist())
                .andReturn().getResponse();
        String setCookie = loginResponse.getHeader("Set-Cookie");
        assertTrue(setCookie.contains("HttpOnly"));
        assertTrue(setCookie.contains("SameSite=Strict"));
        Cookie cookie = new Cookie("acorde_session", loginResponse.getCookie("acorde_session").getValue());
        mvc.perform(get("/api/auth/web/session").cookie(cookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.profile.role").value("GESTOR"))
                .andExpect(jsonPath("$.expiresAt").exists());
        mvc.perform(post("/api/auth/logout").cookie(cookie)).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout").cookie(cookie).header("Authorization", "Basic dGVzdDp0ZXN0"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout").cookie(cookie).header("X-Acorde-Request", "1"))
                .andExpect(status().isNoContent())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Set-Cookie", containsString("Max-Age=0")));
        mvc.perform(get("/api/auth/web/session").cookie(cookie)).andExpect(status().isUnauthorized());
    }

    @Test
    void browserCookieIsInvalidatedWhenRoleChanges() throws Exception {
        String managerToken = login("gestora-a@example.test", PASSWORD, organizationAId);
        var response = mvc.perform(post("/api/auth/web/login").header("X-Acorde-Request", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("colaborador-a@example.test", PASSWORD, organizationAId)))
                .andExpect(status().isOk()).andReturn().getResponse();
        Cookie cookie = new Cookie("acorde_session", response.getCookie("acorde_session").getValue());
        mvc.perform(patch(membersPath(organizationAId) + "/" + collaboratorAId + "/role")
                        .header("Authorization", bearer(managerToken)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"GESTOR\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/auth/web/session").cookie(cookie)).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidCredentialsAreGenericAndDoNotAuthenticate() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("gestora-a@example.test", "wrong-password", organizationAId)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("invalid_credentials"))
                .andExpect(jsonPath("$.message").value("E-mail ou senha inválidos"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("gestora-a@example.test", PASSWORD, organizationBId)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("invalid_credentials"));
    }

    @Test
    void unauthenticatedInvalidAndExpiredTokensAreRejected() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("unauthorized"));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
        String expiredToken = expiredToken();
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(expiredToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void collaboratorCannotListOrChangeOrganizationRoles() throws Exception {
        String token = login("colaborador-a@example.test", PASSWORD, organizationAId);
        mvc.perform(get(membersPath(organizationAId)).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mvc.perform(patch(membersPath(organizationAId) + "/" + collaboratorAId + "/role")
                        .header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"GESTOR\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerCannotReadOrChangeMembersInAnotherOrganization() throws Exception {
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);
        mvc.perform(get(membersPath(organizationBId)).header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
        mvc.perform(patch(membersPath(organizationBId) + "/" + collaboratorBId + "/role")
                        .header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"GESTOR\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(get(membersPath(organizationAId)).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == 'gestor-b@example.test')]").doesNotExist());
    }

    @Test
    void managerRegistersBothRolesAndNewMembersCanSignIn() throws Exception {
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);
        for (MemberRole role : MemberRole.values()) {
            String email = "novo-" + role.name().toLowerCase(Locale.ROOT) + "@example.test";
            String name = "Membro de teste " + role.name();
            String body = objectMapper.writeValueAsString(Map.of("name", "  " + name + "  ", "email",
                    "  " + email.toUpperCase(Locale.ROOT) + "  ", "password", PASSWORD, "role", role.name()));
            String created = mvc.perform(post(membersPath(organizationAId)).header("Authorization", bearer(token))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value(name))
                    .andExpect(jsonPath("$.email").value(email))
                    .andExpect(jsonPath("$.role").value(role.name()))
                    .andExpect(jsonPath("$.password").doesNotExist())
                    .andExpect(jsonPath("$.passwordHash").doesNotExist())
                    .andReturn().getResponse().getContentAsString();
            String memberId = objectMapper.readTree(created).get("id").asText();
            assertTrue(passwordEncoder.matches(PASSWORD, users.findByEmailIgnoreCase(email).orElseThrow().getPasswordHash()));
            String newToken = login(email, PASSWORD, null);
            mvc.perform(get("/api/auth/me").header("Authorization", bearer(newToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.memberId").value(memberId))
                    .andExpect(jsonPath("$.organizationId").value(organizationAId.toString()))
                    .andExpect(jsonPath("$.role").value(role.name()));
            mvc.perform(get(membersPath(organizationAId)).header("Authorization", bearer(newToken)))
                    .andExpect(status().is(role == MemberRole.GESTOR ? 200 : 403));
            mvc.perform(get(membersPath(organizationAId)).header("Authorization", bearer(token)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[?(@.id == '" + memberId + "')].email").value(hasItem(email)));
        }
    }

    @Test
    void deletingActivityRemovesItFromDashboardAndPreservesCalculation() throws Exception {
        String manager = login("gestora-a@example.test", PASSWORD, organizationAId);
        String other = login("gestor-b@example.test", PASSWORD, organizationBId);
        UUID activityId = registerEnergyFixture(manager);
        mvc.perform(delete("/api/carbon/activities/" + activityId).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/carbon/activities/" + activityId).header("Authorization", bearer(manager)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/carbon/activities/" + activityId).header("Authorization", bearer(manager)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.activityCount").value(0));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM registros_emissao WHERE atividade_id = ?", Integer.class, activityId));
        simulationBackfill.run(null);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM registros_emissao WHERE atividade_id = ?", Integer.class, activityId));
    }

    @Test
    void chosenApprovedEnergyFactorIsValidatedAndRemainsSeparateFromTestData() throws Exception {
        String manager = login("gestora-a@example.test", PASSWORD, organizationAId);
        UUID factor = insertSyntheticFactor("ENERGIA_ELETRICA", "kWh", "SIN", "0.2", "2023-01-01", "2023-12-31", "SELECAO-TESTE", "ESCOPO_2", null, null, false);
        mvc.perform(get("/api/factors/energy-choices?region=SIN&start=2023-01-01&end=2023-12-31")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.id == '" + factor + "')].sintetico").value(hasItem(false)));
        String body = objectMapper.writeValueAsString(Map.of("idempotencyKey", UUID.randomUUID(),
                "periodStart", "2023-01-01", "periodEnd", "2023-12-31", "region", "SIN", "consumptionKwh", 100, "factorId", factor));
        String created = mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.synthetic").value(false))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(20)).andReturn().getResponse().getContentAsString();
        UUID id = UUID.fromString(objectMapper.readTree(created).get("id").asText());
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.realEmissionsKgCo2e").value(20))
                .andExpect(jsonPath("$.emissionsKgCo2e").doesNotExist());
        simulationBackfill.run(null);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM registros_emissao WHERE atividade_id = ?", Integer.class, id));
        String wrongPeriod = objectMapper.writeValueAsString(Map.of("idempotencyKey", UUID.randomUUID(),
                "periodStart", "2024-01-01", "periodEnd", "2024-01-31", "region", "SIN", "consumptionKwh", 100, "factorId", factor));
        mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(wrongPeriod)).andExpect(status().isBadRequest());
    }

    @Test
    void managersCanApproveAndRetireFactorsButCollaboratorsCannot() throws Exception {
        String manager = login("gestor-b@example.test", PASSWORD, organizationBId);
        String collaborator = login("colaborador-b@example.test", PASSWORD, organizationBId);
        UUID factor = UUID.randomUUID();
        mvc.perform(get("/api/factors/catalog").header("Authorization", bearer(manager)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/factors/catalog").header("Authorization", bearer(collaborator)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/factors/energy-regions").header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$").value(hasItem("SIN")));
        mvc.perform(post("/api/factors/manage/imports").header("Authorization", bearer(collaborator))
                        .contentType(MediaType.APPLICATION_JSON).content(energyManifest(factor, "0.3")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/factors/manage/imports").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(energyManifest(factor, "0.3")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/factors/catalog").header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.id == '" + factor + "')].status").value(hasItem("RASCUNHO")));
        mvc.perform(post("/api/factors/manage/" + factor + "/approve").header("Authorization", bearer(collaborator))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reference\":\"Teste\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/factors/manage/" + factor + "/approve").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reference\":\"Teste\"}"))
                .andExpect(status().isNoContent());
        assertEquals(managerBId, jdbc.queryForObject("SELECT aprovado_por FROM fatores_emissao WHERE id = ?", UUID.class, factor));
        mvc.perform(post("/api/factors/manage/" + factor + "/retire").header("Authorization", bearer(collaborator))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reference\":\"Teste\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/factors/manage/" + factor + "/retire").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reference\":\"Teste\"}"))
                .andExpect(status().isNoContent());
        assertEquals(managerBId, jdbc.queryForObject("SELECT retirado_por FROM fatores_emissao WHERE id = ?", UUID.class, factor));
    }

    @Test
    void managerEditsAndDeletesGoalsActionsAndMembersWithIsolation() throws Exception {
        String manager = login("gestora-a@example.test", PASSWORD, organizationAId);
        String colleague = login("colaborador-a@example.test", PASSWORD, organizationAId);
        String other = login("gestor-b@example.test", PASSWORD, organizationBId);
        String goal = objectMapper.writeValueAsString(Map.of("category", "ENERGIA_ELETRICA", "basePeriodStart", "2026-01-01",
                "basePeriodEnd", "2026-12-31", "baseValueKgCo2e", 100, "targetPercent", 20, "dueDate", "2027-12-31"));
        String goalId = objectMapper.readTree(mvc.perform(post("/api/goals").header("Authorization", bearer(manager))
                .contentType(MediaType.APPLICATION_JSON).content(goal)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("id").asText();
        mvc.perform(put("/api/goals/" + goalId).header("Authorization", bearer(other)).contentType(MediaType.APPLICATION_JSON).content(goal))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/goals/" + goalId).header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(goal.replace("\"targetPercent\":20", "\"targetPercent\":25")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.targetPercent").value(25));
        String action = objectMapper.writeValueAsString(Map.of("goalId", goalId, "responsibleMemberId", collaboratorAId,
                "title", "Ação de teste", "dueDate", "2027-12-31"));
        String actionId = objectMapper.readTree(mvc.perform(post("/api/actions").header("Authorization", bearer(manager))
                .contentType(MediaType.APPLICATION_JSON).content(action)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("id").asText();
        mvc.perform(put("/api/actions/" + actionId).header("Authorization", bearer(colleague)).contentType(MediaType.APPLICATION_JSON).content(action))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/actions/" + actionId).header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(action.replace("Ação de teste", "Ação editada")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Ação editada"));
        mvc.perform(delete("/api/actions/" + actionId).header("Authorization", bearer(other))).andExpect(status().isNotFound());
        mvc.perform(delete("/api/actions/" + actionId).header("Authorization", bearer(colleague))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/actions/" + actionId).header("Authorization", bearer(manager))).andExpect(status().isNoContent());
        String linkedActionId = objectMapper.readTree(mvc.perform(post("/api/actions").header("Authorization", bearer(manager))
                .contentType(MediaType.APPLICATION_JSON).content(action)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).get("id").asText();
        String duplicateMember = objectMapper.writeValueAsString(Map.of("name", "Nome", "email", "gestor-b@example.test", "role", "COLABORADOR"));
        mvc.perform(put(membersPath(organizationAId) + "/" + collaboratorAId).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(duplicateMember))
                .andExpect(status().isConflict());
        String updatedMember = objectMapper.writeValueAsString(Map.of("name", "Nome atualizado", "email", "atualizado@example.test", "role", "COLABORADOR"));
        mvc.perform(put(membersPath(organizationAId) + "/" + collaboratorAId).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(updatedMember))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Nome atualizado"));
        mvc.perform(delete(membersPath(organizationAId) + "/" + collaboratorAId).header("Authorization", bearer(manager)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(colleague))).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/goals/" + goalId).header("Authorization", bearer(manager))).andExpect(status().isNoContent());
        mvc.perform(get("/api/actions").header("Authorization", bearer(manager))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM acoes_reducao WHERE id = ? AND excluido_em IS NOT NULL", Integer.class, UUID.fromString(linkedActionId)));
    }

    @Test
    void publicRegistrationCreatesAnIndependentOrganizationAndManager() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("organizationName", "  Empresa de teste  ",
                "managerName", "  Gestor independente  ", "email", "  NOVO@example.test  ", "password", PASSWORD));
        mvc.perform(post("/api/organizations").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        assertEquals(3, organizations.count());
        assertEquals(5, users.count());
        assertEquals(5, members.count());
        String token = login("novo@example.test", PASSWORD, null);
        String profile = mvc.perform(get("/api/auth/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Gestor independente"))
                .andExpect(jsonPath("$.organizationName").value("Empresa de teste"))
                .andExpect(jsonPath("$.role").value("GESTOR"))
                .andReturn().getResponse().getContentAsString();
        String organization = objectMapper.readTree(profile).get("organizationId").asText();
        mvc.perform(get("/api/organizations/" + organization + "/members").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(membersPath(organizationAId)).header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void publicRegistrationRejectsDuplicatesAndInvalidDataWithoutCreatingOrganizations() throws Exception {
        String duplicate = objectMapper.writeValueAsString(Map.of("organizationName", "Empresa duplicada",
                "managerName", "Gestor", "email", "GESTORA-A@example.test", "password", PASSWORD));
        mvc.perform(post("/api/organizations").contentType(MediaType.APPLICATION_JSON).content(duplicate))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("email_unavailable"));
        String invalid = objectMapper.writeValueAsString(Map.of("organizationName", " ", "managerName", "Gestor",
                "email", "novo@example.test", "password", PASSWORD));
        mvc.perform(post("/api/organizations").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest());
        assertEquals(2, organizations.count());
        assertEquals(4, users.count());
        assertEquals(4, members.count());
    }

    @Test
    void registrationRejectsAnonymousCollaboratorOtherOrganizationAndInvalidData() throws Exception {
        String collaborator = login("colaborador-a@example.test", PASSWORD, organizationAId);
        String manager = login("gestora-a@example.test", PASSWORD, organizationAId);
        String path = membersPath(organizationAId);
        String email = "novo@example.test";
        String body = memberJson(email, PASSWORD, "GESTOR");
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(path).header("Authorization", bearer(collaborator))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post(membersPath(organizationBId)).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
        mvc.perform(post(path).header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(memberJson(email, PASSWORD, "ADMIN")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(path).header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(memberJson(email, "curta", "GESTOR")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(path).header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(memberJson(email, "é".repeat(37), "GESTOR")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("invalid_password"));
        mvc.perform(post(path).header("Authorization", bearer(manager)).contentType(MediaType.APPLICATION_JSON)
                        .content(memberJson("GESTOR-B@example.test", "outra-senha-de-teste", "GESTOR")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("email_unavailable"));
        assertEquals(4, users.count());
        assertEquals(4, members.count());
        assertTrue(passwordEncoder.matches(PASSWORD, users.findById(userManagerBId).orElseThrow().getPasswordHash()));
    }

    @Test
    void concurrentRegistrationWithTheSameEmailCreatesASingleAccountAndMembership() throws Exception {
        String managerA = login("gestora-a@example.test", PASSWORD, organizationAId);
        String managerB = login("gestor-b@example.test", PASSWORD, organizationBId);
        String bodyA = memberJson("Novo@example.test", PASSWORD, "COLABORADOR");
        String bodyB = memberJson("novo@example.test", PASSWORD, "GESTOR");
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> {
                start.await();
                return mvc.perform(post(membersPath(organizationAId)).header("Authorization", bearer(managerA))
                        .contentType(MediaType.APPLICATION_JSON).content(bodyA)).andReturn().getResponse().getStatus();
            });
            var second = executor.submit(() -> {
                start.await();
                return mvc.perform(post(membersPath(organizationBId)).header("Authorization", bearer(managerB))
                        .contentType(MediaType.APPLICATION_JSON).content(bodyB)).andReturn().getResponse().getStatus();
            });
            start.countDown();
            assertThat(java.util.List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)),
                    containsInAnyOrder(201, 409));
        }
        assertEquals(5, users.count());
        assertEquals(5, members.count());
    }

    @Test
    void logoutRevokesSessionImmediately() throws Exception {
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);
        mvc.perform(post("/api/auth/logout").header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roleChangeRevokesExistingTokensAndCannotRemoveLastManager() throws Exception {
        String managerToken = login("gestora-a@example.test", PASSWORD, organizationAId);
        String collaboratorToken = login("colaborador-a@example.test", PASSWORD, organizationAId);
        mvc.perform(patch(membersPath(organizationAId) + "/" + collaboratorAId + "/role")
                        .header("Authorization", bearer(managerToken)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"GESTOR\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("GESTOR"));
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(collaboratorToken)))
                .andExpect(status().isUnauthorized());
        mvc.perform(patch(membersPath(organizationAId) + "/" + managerAId + "/role")
                        .header("Authorization", bearer(managerToken)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"COLABORADOR\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("self_role_change_not_allowed"));
    }

    @Test
    void loginRequiresExplicitOrganizationWhenAccountHasSeveralMemberships() throws Exception {
        Organization orgB = organizations.findById(organizationBId).orElseThrow();
        UserAccount managerA = users.findById(userManagerAId).orElseThrow();
        UUID secondMembership = UUID.fromString("10000000-0000-0000-0000-000000000005");
        members.save(new OrganizationMember(secondMembership, orgB, managerA, MemberRole.COLABORADOR, true));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "gestora-a@example.test", "password", PASSWORD))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("organization_selection_required"))
                .andExpect(jsonPath("$.memberships.length()").value(2));
    }

    @Test
    void managerRegistersEnergyWithFictitiousFactorAndIdempotencyPreventsDuplicates() throws Exception {
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);
        UUID idempotencyKey = UUID.randomUUID();
        String request = objectMapper.writeValueAsString(Map.of(
                "idempotencyKey", idempotencyKey,
                "periodStart", "2026-01-01", "periodEnd", "2026-01-31",
                "region", "BR-SP", "consumptionKwh", "125.500000"));
        String first = mvc.perform(post("/api/carbon/activities/energy")
                        .header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("ENERGIA_ELETRICA"))
                .andExpect(jsonPath("$.quantity").value(125.5))
                .andExpect(jsonPath("$.unit").value("kWh"))
                .andExpect(jsonPath("$.state").value("VALIDA"))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(12.55))
                .andExpect(jsonPath("$.synthetic").value(true))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(post("/api/carbon/activities/energy")
                        .header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(objectMapper.readTree(first).get("id").asText()));
        mvc.perform(get("/api/carbon/activities").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void collaboratorRegistersFictitiousCommuteAsPassengerKilometers() throws Exception {
        String token = login("colaborador-a@example.test", PASSWORD, organizationAId);
        String request = objectMapper.writeValueAsString(Map.of(
                "idempotencyKey", UUID.randomUUID(), "periodStart", "2026-02-01", "periodEnd", "2026-02-28",
                "region", "BR-SP", "mode", "ONIBUS", "roundTripDistanceKm", "18.250000", "commutingDays", "20"));
        String first = mvc.perform(post("/api/carbon/activities/commutes").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantity").value(365))
                .andExpect(jsonPath("$.unit").value("passageiro-km"))
                .andExpect(jsonPath("$.state").value("VALIDA"))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(18.25))
                .andExpect(jsonPath("$.synthetic").value(true))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(post("/api/carbon/activities/commutes").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(objectMapper.readTree(first).get("id").asText()));
        mvc.perform(get("/api/carbon/activities").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void compatibleSyntheticCommuteFactorUsesPassengerKilometersAndRecordedRegion() throws Exception {
        insertSyntheticFactor("DESLOCAMENTO", "passageiro-km", "BR-SP", "0.0010000000",
                "2026-01-01", "2026-12-31", "synthetic-commute-v1");
        String token = login("colaborador-a@example.test", PASSWORD, organizationAId);
        String request = objectMapper.writeValueAsString(Map.of(
                "idempotencyKey", UUID.randomUUID(), "periodStart", "2026-02-01", "periodEnd", "2026-02-28",
                "region", "BR-SP", "mode", "ONIBUS", "roundTripDistanceKm", "18.25", "commutingDays", "20"));

        String response = mvc.perform(post("/api/carbon/activities/commutes").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantity").value(365))
                .andExpect(jsonPath("$.unit").value("passageiro-km"))
                .andExpect(jsonPath("$.state").value("VALIDA"))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(0.365))
                .andReturn().getResponse().getContentAsString();
        UUID activityId = UUID.fromString(objectMapper.readTree(response).get("id").asText());
        org.junit.jupiter.api.Assertions.assertEquals("BR-SP", jdbc.queryForObject(
                "SELECT regiao FROM dados_deslocamento WHERE atividade_id = ?", String.class, activityId));
    }

    @Test
    void negativeEnergyQuantityIsRejected() throws Exception {
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);
        mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energyRequest(UUID.randomUUID(), "2026-01-01", "2026-01-31", "-1", "BR-SP")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void collaboratorCannotRegisterOrganizationEnergy() throws Exception {
        String token = login("colaborador-a@example.test", PASSWORD, organizationAId);
        String request = objectMapper.writeValueAsString(Map.of(
                "idempotencyKey", UUID.randomUUID(), "periodStart", "2026-01-01", "periodEnd", "2026-01-31",
                "region", "BR-SP", "consumptionKwh", "50"));
        mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isForbidden());
    }

    @Test
    void compatibleSyntheticFactorCalculatesAndSnapshotsDecimalInputs() throws Exception {
        UUID factorId = insertSyntheticFactor("ENERGIA_ELETRICA", "kWh", "BR-SP", "0.1234567890",
                "2026-01-01", "2026-12-31", "synthetic-energy-v1");
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);
        String request = energyRequest(UUID.randomUUID(), "2026-02-01", "2026-02-28", "125.500000", "BR-SP");

        String response = mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.state").value("VALIDA"))
                .andExpect(jsonPath("$.current").value(true))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(15.49382702))
                .andReturn().getResponse().getContentAsString();
        UUID activityId = UUID.fromString(objectMapper.readTree(response).get("id").asText());
        Map<String, Object> snapshot = jdbc.queryForMap("""
                SELECT fator_id, fator_valor_aplicado, fator_fonte_aplicada, fator_versao_aplicada,
                       unidade_atividade_aplicada, quantidade_aplicada, periodo_inicio_aplicado,
                       periodo_fim_aplicado, regiao_aplicada, resultado_kg_co2e
                FROM registros_emissao WHERE atividade_id = ? AND vigente = TRUE
                """, activityId);
        org.junit.jupiter.api.Assertions.assertEquals(factorId, snapshot.get("fator_id"));
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("0.1234567890"), snapshot.get("fator_valor_aplicado"));
        org.junit.jupiter.api.Assertions.assertEquals("synthetic-energy-v1", snapshot.get("fator_versao_aplicada"));
        org.junit.jupiter.api.Assertions.assertEquals(java.sql.Date.valueOf("2026-02-01"), snapshot.get("periodo_inicio_aplicado"));
        org.junit.jupiter.api.Assertions.assertEquals("BR-SP", snapshot.get("regiao_aplicada"));
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("15.49382702"), snapshot.get("resultado_kg_co2e"));
    }

    @Test
    void invalidRegionalFactorsFallBackToTheCompatibleTestFactor() throws Exception {
        insertSyntheticFactor("ENERGIA_ELETRICA", "kWh", "BR-SP", "0.25",
                "2026-01-01", "2026-02-14", "synthetic-partial-validity");
        insertSyntheticFactor("ENERGIA_ELETRICA", "MWh", "BR-SP", "0.25",
                "2026-01-01", "2026-12-31", "synthetic-wrong-unit");
        insertSyntheticFactor("ENERGIA_ELETRICA", "kWh", "BR-SP", "0.25",
                "2026-01-01", "2026-12-31", "synthetic-wrong-scope", "ESCOPO_3");
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);

        mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energyRequest(UUID.randomUUID(), "2026-02-01", "2026-02-28", "100", "BR-SP")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.state").value("VALIDA"))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(10));
    }

    @Test
    void ambiguousFactorsRemainPendingAndDoNotCreateAnEmissionEstimate() throws Exception {
        insertSyntheticFactor("ENERGIA_ELETRICA", "kWh", "BR-SP", "0.10",
                "2026-01-01", "2026-12-31", "synthetic-overlap-v1");
        insertSyntheticFactor("ENERGIA_ELETRICA", "kWh", "BR-SP", "0.11",
                "2026-01-01", "2026-12-31", "synthetic-overlap-v2");
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);

        mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energyRequest(UUID.randomUUID(), "2026-02-01", "2026-02-28", "100", "BR-SP")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.state").value("PENDENTE"))
                .andExpect(jsonPath("$.emissionsKgCo2e").doesNotExist());
    }

    @Test
    void factorVersionsDoNotRewriteExistingCalculationSnapshots() throws Exception {
        insertSyntheticFactor("ENERGIA_ELETRICA", "kWh", "BR-SP", "0.10",
                "2026-01-01", "2026-12-31", "synthetic-snapshot-v1");
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);
        String response = mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energyRequest(UUID.randomUUID(), "2026-02-01", "2026-02-28", "100", "BR-SP")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        UUID activityId = UUID.fromString(objectMapper.readTree(response).get("id").asText());
        insertSyntheticFactor("ENERGIA_ELETRICA", "kWh", "BR-SP", "0.20",
                "2026-01-01", "2026-12-31", "synthetic-snapshot-v2");

        Map<String, Object> snapshot = jdbc.queryForMap("""
                SELECT fator_versao_aplicada, fator_valor_aplicado, resultado_kg_co2e
                FROM registros_emissao WHERE atividade_id = ? AND vigente = TRUE
                """, activityId);
        org.junit.jupiter.api.Assertions.assertEquals("synthetic-snapshot-v1", snapshot.get("fator_versao_aplicada"));
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("0.1000000000"), snapshot.get("fator_valor_aplicado"));
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigDecimal("10.00000000"), snapshot.get("resultado_kg_co2e"));
    }

    @Test
    void pendingEnergyCanBeReprocessedWithoutRegisteringTheActivityAgain() throws Exception {
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);
        String response = mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energyRequest(UUID.randomUUID(), "2026-02-01", "2026-02-28", "100", " BR-SP ")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.canReprocess").value(true))
                .andReturn().getResponse().getContentAsString();
        String activityId = objectMapper.readTree(response).get("id").asText();
        markLegacyPending(UUID.fromString(activityId));

        String collaborator = login("colaborador-a@example.test", PASSWORD, organizationAId);
        mvc.perform(post("/api/carbon/activities/" + activityId + "/reprocess")
                        .header("Authorization", bearer(collaborator)))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/carbon/activities/" + activityId + "/reprocess")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(activityId))
                .andExpect(jsonPath("$.revision").value(2))
                .andExpect(jsonPath("$.state").value("VALIDA"))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(10.0));
        mvc.perform(get("/api/carbon/activities/" + activityId + "/calculations")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].state").value("PENDENTE"))
                .andExpect(jsonPath("$[1].current").value(true));
    }

    @Test
    void explicitReprocessingKeepsHistoryAndOnlyOneCurrentValidRevision() throws Exception {
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);
        String response = mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energyRequest(UUID.randomUUID(), "2026-02-01", "2026-02-28", "100", "BR-SP")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.emissionsKgCo2e").value(10.0))
                .andReturn().getResponse().getContentAsString();
        String activityId = objectMapper.readTree(response).get("id").asText();
        insertSyntheticFactor("ENERGIA_ELETRICA", "kWh", "BR-SP", "0.20",
                "2026-01-01", "2026-12-31", "synthetic-region-v2");

        mvc.perform(post("/api/carbon/activities/" + activityId + "/reprocess")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revision").value(2))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(20.0))
                .andExpect(jsonPath("$.current").value(true));
        mvc.perform(get("/api/carbon/activities/" + activityId + "/calculations")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].factorVersion").value(AcademicDemoFactors.BATCH))
                .andExpect(jsonPath("$[0].state").value("SUBSTITUIDA"))
                .andExpect(jsonPath("$[0].current").value(false))
                .andExpect(jsonPath("$[1].factorVersion").value("synthetic-region-v2"))
                .andExpect(jsonPath("$[1].current").value(true));
        org.junit.jupiter.api.Assertions.assertEquals(1,
                jdbc.queryForObject("SELECT COUNT(*) FROM registros_emissao WHERE atividade_id = ? AND vigente = TRUE",
                        Integer.class, UUID.fromString(activityId)));
    }

    @Test
    void activityRevisionPreservesThePriorCalculationAndUsesUpdatedQuantity() throws Exception {
        insertSyntheticFactor("ENERGIA_ELETRICA", "kWh", "BR-SP", "0.10",
                "2026-01-01", "2026-12-31", "synthetic-activity-revision");
        String token = login("gestora-a@example.test", PASSWORD, organizationAId);
        String response = mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energyRequest(UUID.randomUUID(), "2026-02-01", "2026-02-28", "100", "BR-SP")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.emissionsKgCo2e").value(10.0))
                .andReturn().getResponse().getContentAsString();
        String activityId = objectMapper.readTree(response).get("id").asText();
        String revision = objectMapper.writeValueAsString(Map.of(
                "periodStart", "2026-03-01", "periodEnd", "2026-03-31", "region", "BR-SP", "consumptionKwh", "200"));

        mvc.perform(put("/api/carbon/activities/" + activityId).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(revision))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(200))
                .andExpect(jsonPath("$.revision").value(2))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(20.0));
        mvc.perform(get("/api/carbon/activities/" + activityId + "/calculations")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].activityQuantity").value(100))
                .andExpect(jsonPath("$[0].periodStart").value("2026-02-01"))
                .andExpect(jsonPath("$[0].emissionsKgCo2e").value(10))
                .andExpect(jsonPath("$[0].state").value("SUBSTITUIDA"))
                .andExpect(jsonPath("$[1].activityQuantity").value(200))
                .andExpect(jsonPath("$[1].periodStart").value("2026-03-01"))
                .andExpect(jsonPath("$[1].current").value(true));
    }

    @Test
    void catalogCuratorImportsIdempotentlyAndApprovedFactorsStayOutOfTestCalculations() throws Exception {
        String path = "/api/factors/manage";
        String curator = login("gestora-a@example.test", PASSWORD, organizationAId);
        String regularManager = login("gestor-b@example.test", PASSWORD, organizationBId);
        UUID factor = UUID.randomUUID();
        String manifest = energyManifest(factor, "0.30");
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).header("Authorization", bearer(regularManager))).andExpect(status().isOk());
        mvc.perform(post(path + "/imports").header("Authorization", bearer(regularManager))
                        .contentType(MediaType.APPLICATION_JSON).content(manifest)).andExpect(status().isOk())
                .andExpect(jsonPath("$.inserted").value(1));
        mvc.perform(post(path + "/imports").header("Authorization", bearer(curator))
                        .contentType(MediaType.APPLICATION_JSON).content(manifest))
                .andExpect(status().isOk()).andExpect(jsonPath("$.unchanged").value(1));
        mvc.perform(post(path + "/imports").header("Authorization", bearer(curator))
                        .contentType(MediaType.APPLICATION_JSON).content(manifest))
                .andExpect(status().isOk()).andExpect(jsonPath("$.unchanged").value(1));
        mvc.perform(post(path + "/imports").header("Authorization", bearer(curator))
                        .contentType(MediaType.APPLICATION_JSON).content(energyManifest(factor, "0.20")))
                .andExpect(status().isConflict());
        mvc.perform(get(path + "?status=RASCUNHO").header("Authorization", bearer(curator)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.factors[0].id").value(factor.toString()));
        mvc.perform(get("/api/factors?category=ENERGIA_ELETRICA&region=SIN&date=2026-02-01")
                        .header("Authorization", bearer(curator)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].sintetico").value(true));
        String activity = mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(curator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energyRequest(UUID.randomUUID(), "2026-02-01", "2026-02-28", "100", "sin")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.state").value("VALIDA"))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(post(path + "/" + factor + "/approve").header("Authorization", bearer(curator))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reference\":\"Aprovação de teste\"}"))
                .andExpect(status().isNoContent());
        UUID overlappingFactor = UUID.randomUUID();
        mvc.perform(post(path + "/imports").header("Authorization", bearer(curator))
                        .contentType(MediaType.APPLICATION_JSON).content(energyManifest(overlappingFactor, "0.25")))
                .andExpect(status().isOk());
        mvc.perform(post(path + "/" + overlappingFactor + "/approve").header("Authorization", bearer(curator))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reference\":\"Aprovação de teste\"}"))
                .andExpect(status().isConflict());
        String activityPath = "/api/carbon/activities/" + objectMapper.readTree(activity).get("id").asText();
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(post(activityPath + "/reprocess").header("Authorization", bearer(curator)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.revision").value(1))
                    .andExpect(jsonPath("$.emissionsKgCo2e").value(10));
        }
        mvc.perform(get(activityPath + "/calculations").header("Authorization", bearer(curator)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].factorVersion").value(AcademicDemoFactors.BATCH))
                .andExpect(jsonPath("$[0].synthetic").value(true));
    }

    @Test
    void commuteRevisionsRetainFuelAndOccupancyAndUseTheFactorForEachMode() throws Exception {
        insertSyntheticFactor("DESLOCAMENTO", "veiculo-km", "BR-SP", "0.20",
                "2026-01-01", "2026-12-31", "approved-car", "ESCOPO_3", "CARRO", "GASOLINA", false);
        String token = login("colaborador-a@example.test", PASSWORD, organizationAId);
        String path = "/api/carbon/activities";
        var car = new java.util.HashMap<String, Object>(Map.of(
                "idempotencyKey", UUID.randomUUID(), "periodStart", "2026-02-01", "periodEnd", "2026-02-28",
                "region", "BR-SP", "mode", "CARRO", "roundTripDistanceKm", "20", "commutingDays", "5"));
        String created = mvc.perform(post(path + "/commutes").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(car)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.emissionsKgCo2e").value(11))
                .andReturn().getResponse().getContentAsString();
        String activityPath = path + "/" + objectMapper.readTree(created).get("id").asText();
        car.remove("idempotencyKey");
        car.put("fuel", "gasolina");
        mvc.perform(put(activityPath).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(car)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.emissionsKgCo2e").value(11));
        car.put("occupancy", 2);
        mvc.perform(put(activityPath).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(car)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.emissionsKgCo2e").value(11))
                .andExpect(jsonPath("$.inputs.fuel").value("GASOLINA"));
        mvc.perform(get(activityPath + "/calculations").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[2].factorQuantity").value(100))
                .andExpect(jsonPath("$[2].occupancy").value(2));
        car.put("idempotencyKey", UUID.randomUUID());
        car.put("mode", "ONIBUS");
        mvc.perform(post(path + "/commutes").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(car)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.state").value("VALIDA"))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(5));
    }

    @Test
    void walkingAndUnmotorizedCyclingProduceTraceableOperationalZero() throws Exception {
        String token = login("colaborador-a@example.test", PASSWORD, organizationAId);
        for (String mode : java.util.List.of("A_PE", "BICICLETA")) {
            String body = registerCommute(token, mode, 0);
            String id = objectMapper.readTree(body).get("id").asText();
            mvc.perform(get("/api/carbon/activities/" + id + "/calculations")
                            .header("Authorization", bearer(token)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].factorBoundary").value("OPERACIONAL_DIRETA"))
                    .andExpect(jsonPath("$[0].factorAssumptions", containsString("Ciclo de vida não calculado")))
                    .andExpect(jsonPath("$[0].synthetic").value(true));
        }
    }

    @Test
    void fictitiousCatalogIsIdempotentAndDashboardIncludesEverySupportedSource() throws Exception {
        academicDemo.run(null);
        academicDemo.run(null);
        org.junit.jupiter.api.Assertions.assertEquals(8,
                jdbc.queryForObject("SELECT COUNT(*) FROM fatores_emissao WHERE lote = 'DEMO-ACADEMICA-2'", Integer.class));
        String demoUser = login("colaborador-b@example.test", PASSWORD, organizationBId);
        for (var example : Map.of("CARRO", 11, "MOTO", 7, "ONIBUS", 5, "METRO", 2, "TREM", 3,
                "A_PE", 0, "BICICLETA", 0).entrySet()) {
            String body = registerCommute(demoUser, example.getKey(), example.getValue());
            org.junit.jupiter.api.Assertions.assertTrue(objectMapper.readTree(body).get("synthetic").asBoolean());
        }
        String regular = login("colaborador-a@example.test", PASSWORD, organizationAId);
        mvc.perform(get("/api/factors?category=DESLOCAMENTO&region=BR-SP&date=2026-02-01")
                        .header("Authorization", bearer(regular)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[?(@.sintetico == false)]").isEmpty());
        String demoManager = login("gestor-b@example.test", PASSWORD, organizationBId);
        String energy = energyRequest(UUID.randomUUID(), "1990-01-01", "2100-01-31", "100", "REDE-TESTE");
        String body = mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(demoManager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energy))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.state").value("VALIDA"))
                .andExpect(jsonPath("$.synthetic").value(true)).andExpect(jsonPath("$.emissionsKgCo2e").value(10))
                .andReturn().getResponse().getContentAsString();
        String energyId = objectMapper.readTree(body).get("id").asText();
        mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(demoManager))
                        .contentType(MediaType.APPLICATION_JSON).content(energy))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(energyId))
                .andExpect(jsonPath("$.revision").value(1));
        mvc.perform(get("/api/factors?category=ENERGIA_ELETRICA&region=REDE-TESTE&date=2100-01-31")
                        .header("Authorization", bearer(demoManager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].sintetico").value(true));
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(demoManager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.emissionsKgCo2e").value(38))
                .andExpect(jsonPath("$.activityCount").value(8))
                .andExpect(jsonPath("$.sources[1].category").value("ENERGIA_ELETRICA"))
                .andExpect(jsonPath("$.sources[1].emissionsKgCo2e").value(10));
        mvc.perform(get("/api/dashboard?from=2026-03-01&to=2026-03-31").header("Authorization", bearer(demoManager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.emissionsKgCo2e").doesNotExist());
        String regularManager = login("gestora-a@example.test", PASSWORD, organizationAId);
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(regularManager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.activityCount").value(0));
        mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(regularManager))
                        .contentType(MediaType.APPLICATION_JSON).content(energy))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.state").value("VALIDA"))
                .andExpect(jsonPath("$.synthetic").value(true));
    }

    @Test
    void demoCommuteCalculatesWithFuelAndRetainsInputsWithoutAllocatingByOccupancy() throws Exception {
        String token = login("colaborador-b@example.test", PASSWORD, organizationBId);
        String path = "/api/carbon/activities";
        String response = mvc.perform(post(path + "/commutes").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(Map.of(
                                "idempotencyKey", UUID.randomUUID(), "periodStart", "2026-02-01",
                                "periodEnd", "2026-02-28", "region", "BR-MG", "mode", "CARRO", "fuel", "ETANOL",
                                "occupancy", 2, "roundTripDistanceKm", "20", "commutingDays", "5"))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.state").value("VALIDA"))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(11))
                .andExpect(jsonPath("$.synthetic").value(true))
                .andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(response).get("id").asText();
        mvc.perform(get(path + "/" + id + "/calculations").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].factorActivityUnit").value("passageiro-km"))
                .andExpect(jsonPath("$[0].factorQuantity").value(100))
                .andExpect(jsonPath("$[0].fuel").value("ETANOL")).andExpect(jsonPath("$[0].occupancy").value(2));
        mvc.perform(post(path + "/" + id + "/reprocess").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.revision").value(1));
    }

    private String registerCommute(String token, String mode, int expectedResult) throws Exception {
        return mvc.perform(post("/api/carbon/activities/commutes").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(Map.of(
                                "idempotencyKey", UUID.randomUUID(), "periodStart", "2026-02-01",
                                "periodEnd", "2026-02-28", "region", "BR-SP", "mode", mode,
                                "roundTripDistanceKm", "20", "commutingDays", "5"))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.state").value("VALIDA"))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(expectedResult))
                .andReturn().getResponse().getContentAsString();
    }

    private String energyManifest(UUID id, String value) {
        return """
                {"schemaVersion":1,"batch":"FIXTURE-TESTE","factors":[{
                  "id":"%s","category":"ENERGIA_ELETRICA","region":"SIN","unit":"kWh","value":"%s",
                  "validFrom":"2026-02-01","validTo":"2026-02-28","source":"Fonte sintética de teste",
                  "sourceUrl":"https://example.test/fixture","sourceReference":"Célula de teste",
                  "version":"%s","gases":"CO₂ de teste","method":"LOCATION_BASED","assumptions":"Somente teste."
                }]}
                """.formatted(id, value, id);
    }

    @Test
    void activityHistoryIsIsolatedBetweenOrganizations() throws Exception {
        String managerA = login("gestora-a@example.test", PASSWORD, organizationAId);
        String managerB = login("gestor-b@example.test", PASSWORD, organizationBId);
        String response = mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(managerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energyRequest(UUID.randomUUID(), "2026-01-01", "2026-01-31", "50", "BR-SP")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String activityId = objectMapper.readTree(response).get("id").asText();

        mvc.perform(get("/api/carbon/activities").header("Authorization", bearer(managerB)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/carbon/activities/" + activityId).header("Authorization", bearer(managerB)))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/carbon/activities/" + activityId + "/reprocess")
                        .header("Authorization", bearer(managerB)))
                .andExpect(status().isNotFound());
    }

    @Test
    void dashboardAggregatesOnlyCurrentValidCalculationsAndIsOrganizationScoped() throws Exception {
        String managerA = login("gestora-a@example.test", PASSWORD, organizationAId);
        String managerB = login("gestor-b@example.test", PASSWORD, organizationBId);
        String collaboratorA = login("colaborador-a@example.test", PASSWORD, organizationAId);
        String pending = mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(managerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energyRequest(UUID.randomUUID(), "2026-01-01", "2026-01-31", "50", "BR-SP")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        markLegacyPending(UUID.fromString(objectMapper.readTree(pending).get("id").asText()));
        mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(managerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energyRequest(UUID.randomUUID(), "2026-02-01", "2026-02-28", "100", "BR-SP")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.state").value("VALIDA"));

        mvc.perform(get("/api/dashboard").header("Authorization", bearer(managerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activityCount").value(2))
                .andExpect(jsonPath("$.pendingCount").value(1))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(10))
                .andExpect(jsonPath("$.sources[1].validCount").value(1))
                .andExpect(jsonPath("$.periods.length()").value(2));
        mvc.perform(get("/api/dashboard?from=2026-02-01&to=2026-02-28")
                        .header("Authorization", bearer(managerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activityCount").value(1))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(10));
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(managerB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activityCount").value(0))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(org.hamcrest.Matchers.nullValue()));
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(collaboratorA)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/dashboard?from=2026-02-28&to=2026-02-01")
                        .header("Authorization", bearer(managerA)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void startupRecalculatesPendingAndPreservesPreviouslyApprovedActivities() throws Exception {
        String manager = login("gestora-a@example.test", PASSWORD, organizationAId);
        String path = "/api/carbon/activities";
        UUID legacyFactor = insertSyntheticFactor("ENERGIA_ELETRICA", "kWh", "BR-SP", "0.40",
                "2026-01-01", "2026-12-31", "approved-energy", "ESCOPO_2", null, null, false);
        UUID pending = registerEnergyFixture(manager);
        markLegacyPending(pending);
        UUID validWithApprovedFactor = registerEnergyFixture(manager);
        jdbc.update("""
                UPDATE registros_emissao SET fator_id = ?, fator_valor_aplicado = 0.40,
                    fator_versao_aplicada = 'approved-energy', resultado_kg_co2e = 40
                WHERE atividade_id = ? AND vigente = TRUE
                """, legacyFactor, validWithApprovedFactor);
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.emissionsKgCo2e").doesNotExist());

        simulationBackfill.run(null);
        simulationBackfill.run(null);

        mvc.perform(get(path + "/" + pending + "/calculations").header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].state").value("PENDENTE"))
                .andExpect(jsonPath("$[1].emissionsKgCo2e").value(10));
        mvc.perform(get(path + "/" + validWithApprovedFactor + "/calculations").header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].state").value("VALIDA"))
                .andExpect(jsonPath("$[0].emissionsKgCo2e").value(40))
                .andExpect(jsonPath("$[0].current").value(true));
        mvc.perform(post(path + "/" + validWithApprovedFactor + "/reprocess").header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.emissionsKgCo2e").value(40));
        mvc.perform(get("/api/dashboard").header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.activityCount").value(2))
                .andExpect(jsonPath("$.pendingCount").value(0))
                .andExpect(jsonPath("$.emissionsKgCo2e").value(10))
                .andExpect(jsonPath("$.realEmissionsKgCo2e").value(40));
    }

    @Test
    void goalsAndAssignedActionsRespectOrganizationAndRoleBoundaries() throws Exception {
        String managerA = login("gestora-a@example.test", PASSWORD, organizationAId);
        String managerB = login("gestor-b@example.test", PASSWORD, organizationBId);
        String collaboratorA = login("colaborador-a@example.test", PASSWORD, organizationAId);
        String collaboratorB = login("colaborador-b@example.test", PASSWORD, organizationBId);
        String goalBody = objectMapper.writeValueAsString(Map.of(
                "category", "ENERGIA_ELETRICA", "basePeriodStart", "2025-01-01", "basePeriodEnd", "2025-12-31",
                "baseValueKgCo2e", "0", "targetPercent", "15", "dueDate", "2027-12-31"));
        String goal = mvc.perform(post("/api/goals").header("Authorization", bearer(managerA))
                        .contentType(MediaType.APPLICATION_JSON).content(goalBody))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.state").value("ATIVA"))
                .andExpect(jsonPath("$.baseValueKgCo2e").value(0))
                .andReturn().getResponse().getContentAsString();
        String goalId = objectMapper.readTree(goal).get("id").asText();
        mvc.perform(patch("/api/goals/" + goalId + "/state").header("Authorization", bearer(collaboratorA))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"state\":\"CONCLUIDA\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/goals/" + goalId + "/state").header("Authorization", bearer(managerB))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"state\":\"CONCLUIDA\"}"))
                .andExpect(status().isNotFound());
        String actionBody = objectMapper.writeValueAsString(Map.of(
                "goalId", goalId, "responsibleMemberId", collaboratorAId, "title", "Revisar iluminação",
                "description", "Ação de demonstração operacional", "dueDate", "2027-06-30"));
        String action = mvc.perform(post("/api/actions").header("Authorization", bearer(managerA))
                        .contentType(MediaType.APPLICATION_JSON).content(actionBody))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.state").value("PLANEJADA"))
                .andReturn().getResponse().getContentAsString();
        String actionId = objectMapper.readTree(action).get("id").asText();

        mvc.perform(post("/api/goals").header("Authorization", bearer(collaboratorA))
                        .contentType(MediaType.APPLICATION_JSON).content(goalBody))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/actions").header("Authorization", bearer(collaboratorA)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/actions").header("Authorization", bearer(collaboratorB)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(patch("/api/actions/" + actionId + "/state").header("Authorization", bearer(collaboratorB))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"state\":\"CONCLUIDA\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/api/actions/" + actionId + "/state").header("Authorization", bearer(collaboratorA))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"state\":\"CONCLUIDA\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/actions/" + actionId + "/state").header("Authorization", bearer(collaboratorA))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"state\":\"EM_ANDAMENTO\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.state").value("EM_ANDAMENTO"));
        mvc.perform(patch("/api/actions/" + actionId + "/state").header("Authorization", bearer(collaboratorA))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"state\":\"CANCELADA\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/actions/" + actionId + "/state").header("Authorization", bearer(collaboratorA))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"state\":\"CONCLUIDA\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.state").value("CONCLUIDA"));
        org.junit.jupiter.api.Assertions.assertEquals(0,
                jdbc.queryForObject("SELECT COUNT(*) FROM registros_emissao", Integer.class));
        mvc.perform(get("/api/goals").header("Authorization", bearer(managerB)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(patch("/api/goals/" + goalId + "/state").header("Authorization", bearer(managerA))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"state\":\"CONCLUIDA\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.state").value("CONCLUIDA"));

        String futureTenYears = java.time.LocalDate.now().plusYears(10).toString();
        String futureHundredYears = java.time.LocalDate.now().plusYears(100).toString();
        String validLongTermGoal = objectMapper.writeValueAsString(Map.of(
                "category", "ENERGIA_ELETRICA", "basePeriodStart", "2025-01-01", "basePeriodEnd", "2025-12-31",
                "baseValueKgCo2e", "100", "targetPercent", "20", "dueDate", futureTenYears));
        mvc.perform(post("/api/goals").header("Authorization", bearer(managerA))
                        .contentType(MediaType.APPLICATION_JSON).content(validLongTermGoal))
                .andExpect(status().isCreated());
        String invalidHundredYearGoal = objectMapper.writeValueAsString(Map.of(
                "category", "ENERGIA_ELETRICA", "basePeriodStart", "2025-01-01", "basePeriodEnd", "2025-12-31",
                "baseValueKgCo2e", "100", "targetPercent", "20", "dueDate", futureHundredYears));
        mvc.perform(post("/api/goals").header("Authorization", bearer(managerA))
                        .contentType(MediaType.APPLICATION_JSON).content(invalidHundredYearGoal))
                .andExpect(status().isBadRequest());
    }

    private UUID insertSyntheticFactor(String category, String unit, String region, String value,
                                      String validFrom, String validTo, String version) {
        String scope = category.equals("ENERGIA_ELETRICA") ? "ESCOPO_2" : "ESCOPO_3";
        return insertSyntheticFactor(category, unit, region, value, validFrom, validTo, version, scope);
    }

    private UUID insertSyntheticFactor(String category, String unit, String region, String value,
                                       String validFrom, String validTo, String version, String scope) {
        return insertSyntheticFactor(category, unit, region, value, validFrom, validTo, version, scope,
                category.equals("DESLOCAMENTO") ? "ONIBUS" : null, null, true);
    }

    private UUID insertSyntheticFactor(String category, String unit, String region, String value,
                                       String validFrom, String validTo, String version, String scope, String mode,
                                       String fuel, boolean synthetic) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO fatores_emissao(id, categoria, escopo, valor, unidade_atividade, unidade_resultado,
                    fonte, versao, valido_desde, valido_ate, regiao, premissas, status, modalidade, combustivel,
                    limite, gases, metodo, fonte_url, referencia_fonte, lote, aprovado_por, aprovado_em, referencia_aprovacao, sintetico)
                VALUES (?, ?, ?, ?, ?, 'kg CO2e', 'Fixture sintética somente para teste automatizado',
                    ?, ?, ?, ?, 'Premissas artificiais; não representam fator ambiental real.', ?,
                    ?, ?, ?, 'Gases sintéticos', 'Método de teste', 'https://example.test/fixture', 'Fixture de teste',
                    ?, ?, CURRENT_TIMESTAMP, 'Fixture de teste', ?)
                """, id, category, scope, new java.math.BigDecimal(value), unit, version,
                java.time.LocalDate.parse(validFrom), java.time.LocalDate.parse(validTo), region,
                synthetic ? "TESTE" : "APROVADO", mode, fuel,
                category.equals("ENERGIA_ELETRICA") ? "GERACAO_REDE" : "OPERACAO_TRANSPORTE",
                synthetic ? AcademicDemoFactors.BATCH : "TESTE-AUTOMATIZADO", managerAId, synthetic);
        return id;
    }

    private String energyRequest(UUID idempotencyKey, String start, String end, String quantity, String region) throws Exception {
        return objectMapper.writeValueAsString(Map.of("idempotencyKey", idempotencyKey,
                "periodStart", start, "periodEnd", end, "region", region, "consumptionKwh", quantity));
    }

    private UUID registerEnergyFixture(String token) throws Exception {
        String body = mvc.perform(post("/api/carbon/activities/energy").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(energyRequest(UUID.randomUUID(), "2026-02-01", "2026-02-28", "100", "BR-SP")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(body).get("id").asText());
    }

    private void markLegacyPending(UUID activityId) {
        jdbc.update("""
                UPDATE registros_emissao SET estado = 'PENDENTE', vigente = FALSE, fator_id = NULL,
                    fator_valor_aplicado = NULL, fator_fonte_aplicada = NULL, fator_versao_aplicada = NULL,
                    fator_escopo_aplicado = NULL, fator_regiao_aplicada = NULL, fator_premissas_aplicadas = NULL,
                    fator_unidade_aplicada = NULL, resultado_kg_co2e = NULL, unidade_resultado = NULL,
                    quantidade_fator_aplicada = NULL, justificativa = 'Aguardando fator'
                WHERE atividade_id = ?
                """, activityId);
        jdbc.update("UPDATE atividades_emissoras SET estado = 'PENDENTE', justificativa_pendencia = 'Aguardando fator' WHERE id = ?",
                activityId);
    }

    private String login(String email, String password, UUID organizationId) throws Exception {
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, password, organizationId)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode body = objectMapper.readTree(response);
        return body.get("accessToken").asText();
    }

    private String expiredToken() {
        Instant now = Instant.now();
        return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().issuer("acorde-api-test").subject(userManagerAId.toString())
                        .issuedAt(now.minusSeconds(120)).expiresAt(now.minusSeconds(60))
                        .id(UUID.randomUUID().toString()).claim("organization_id", organizationAId.toString())
                        .claim("member_id", managerAId.toString()).claim("role", "GESTOR").build())).getTokenValue();
    }

    private String loginJson(String email, String password, UUID organizationId) throws Exception {
        return objectMapper.writeValueAsString(organizationId == null ? Map.of("email", email, "password", password)
                : Map.of("email", email, "password", password, "organizationId", organizationId));
    }

    private String memberJson(String email, String password, String role) throws Exception {
        return objectMapper.writeValueAsString(Map.of("name", "Novo membro de teste", "email", email,
                "password", password, "role", role));
    }

    private String membersPath(UUID organizationId) {
        return "/api/organizations/" + organizationId + "/members";
    }

    private String bearer(String token) { return "Bearer " + token; }
}
