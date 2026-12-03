package br.com.acorde.organizacoes.repository;

import br.com.acorde.organizacoes.model.UserAccount;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);

    @Modifying
    @Query(value = """
            INSERT INTO usuarios (id, nome, email, senha_hash)
            VALUES (:id, :name, :email, :passwordHash)
            ON CONFLICT (LOWER(email)) DO NOTHING
            """, nativeQuery = true)
    int insertIfEmailAvailable(@Param("id") UUID id, @Param("name") String name,
                               @Param("email") String email, @Param("passwordHash") String passwordHash);
}
