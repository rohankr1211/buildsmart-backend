package com.buildsmart.dto;

import com.buildsmart.entity.ApprovalStatus;
import com.buildsmart.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;

public class AuthDtos {

    @Data
    public static class RegisterCompanyRequest {
        @NotBlank
        private String companyName;

        @NotBlank
        @Email
        private String email;

        @NotBlank
        @Size(min = 8, max = 64)
        private String password;
    }

    @Data
    public static class RegisterCompanyResponse {
        private Long companyId;
        private String companyName;
        private String ceoEmail;
        private ApprovalStatus status;
    }

    @Data
    public static class LoginRequest {
        @NotBlank
        @Email
        private String email;

        @NotBlank
        private String password;
    }

    @Data
    @Builder
    public static class LoginResponse {
        private String token;
        private Role role;
        private boolean firstLogin;
        private ApprovalStatus companyStatus;
    }
}

