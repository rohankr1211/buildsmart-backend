package com.buildsmart.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

public class UserDtos {

    @Data
    public static class ChangePasswordRequest {

        @NotBlank
        private String oldPassword;

        @NotBlank
        @Size(min = 8, max = 64)
        private String newPassword;
    }
}

