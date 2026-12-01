package br.com.acorde.organizacoes.service;

import br.com.acorde.organizacoes.model.MemberRole;
import br.com.acorde.organizacoes.model.Organization;
import br.com.acorde.organizacoes.model.OrganizationMember;
import br.com.acorde.organizacoes.model.UserAccount;
import br.com.acorde.organizacoes.repository.OrganizationMemberRepository;
import br.com.acorde.organizacoes.repository.OrganizationRepository;
import br.com.acorde.organizacoes.repository.UserAccountRepository;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("local-demo")
public class DemoDataInitializer implements ApplicationRunner {
    private final OrganizationRepository organizations;
    private final UserAccountRepository users;
    private final OrganizationMemberRepository members;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DemoDataInitializer(OrganizationRepository organizations,
                               UserAccountRepository users,
                               OrganizationMemberRepository members,
                               PasswordEncoder passwordEncoder,
                               @Value("${acorde.demo.password:}") String demoPassword) {
        this.organizations = organizations;
        this.users = users;
        this.members = members;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        byte[] passwordBytes = demoPassword.getBytes(StandardCharsets.UTF_8);
        if (passwordBytes.length < 12 || passwordBytes.length > 72) {
            throw new IllegalStateException("ACORDE_DEMO_PASSWORD must be between 12 and 72 UTF-8 bytes for local-demo");
        }
        long organizationCount = organizations.count();
        long userCount = users.count();
        long memberCount = members.count();
        if (organizationCount + userCount + memberCount > 0) return;

        Organization orgA = organizations.save(new Organization(UUID.randomUUID(), "Organização de demonstração A"));
        Organization orgB = organizations.save(new Organization(UUID.randomUUID(), "Organização de demonstração B"));
        String hash = passwordEncoder.encode(demoPassword);
        UserAccount managerA = newUser("Gestor A", "gestor-a@acorde.local", hash);
        UserAccount collaboratorA = newUser("Colaborador A", "colaborador-a@acorde.local", hash);
        UserAccount managerB = newUser("Gestor B", "gestor-b@acorde.local", hash);
        UserAccount collaboratorB = newUser("Colaborador B", "colaborador-b@acorde.local", hash);
        users.saveAll(java.util.List.of(managerA, collaboratorA, managerB, collaboratorB));
        members.saveAll(java.util.List.of(
                new OrganizationMember(UUID.randomUUID(), orgA, managerA, MemberRole.GESTOR, true),
                new OrganizationMember(UUID.randomUUID(), orgA, collaboratorA, MemberRole.COLABORADOR, true),
                new OrganizationMember(UUID.randomUUID(), orgB, managerB, MemberRole.GESTOR, true),
                new OrganizationMember(UUID.randomUUID(), orgB, collaboratorB, MemberRole.COLABORADOR, true)));
    }

    private UserAccount newUser(String name, String email, String passwordHash) {
        return new UserAccount(UUID.randomUUID(), name, email, passwordHash, true);
    }
}
