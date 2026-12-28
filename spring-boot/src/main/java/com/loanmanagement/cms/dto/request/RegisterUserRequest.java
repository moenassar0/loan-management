package com.loanmanagement.cms.dto.request;

import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;

@Getter
public final class RegisterUserRequest {
    @NotBlank
    @Size(max = 120)
    private final String fullName;

    @NotBlank
    @Email
    @Size(max = 254)
    private final String email;

    @NotBlank
    @Size(min = 12, max = 128)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private final String password;

    @Size(max = 64)
    private final String role;

    @JsonCreator
    public RegisterUserRequest(@JsonProperty("fullName") String fullName,
                               @JsonProperty("email") String email,
                               @JsonProperty("password") String password,
                               @JsonProperty("role") String role) {
        this.fullName = fullName == null ? null : fullName.strip();
        this.email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
        this.password = password;
        this.role = role;
    }
}
