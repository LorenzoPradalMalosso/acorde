package br.com.acorde.organizacoes.dto;

import br.com.acorde.organizacoes.model.MemberRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;

public record UpdateMemberRequest(@NotBlank @Size(max = 160) String name,
                                  @NotBlank @Email @Size(max = 255) String email,
                                  @NotNull MemberRole role) {
    public UpdateMemberRequest {
        if (name != null) name = name.strip();
        if (email != null) email = email.strip().toLowerCase(Locale.ROOT);
    }
}
