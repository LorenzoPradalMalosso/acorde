package br.com.acorde.organizacoes.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;

public record RegisterOrganizationRequest(
        @NotBlank @Size(max = 160) String organizationName,
        @NotBlank @Size(max = 160) String managerName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 12, max = 72) String password) {
    public RegisterOrganizationRequest {
        if (organizationName != null) organizationName = organizationName.strip();
        if (managerName != null) managerName = managerName.strip();
        if (email != null) email = email.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() { return "RegisterOrganizationRequest[]"; }
}
