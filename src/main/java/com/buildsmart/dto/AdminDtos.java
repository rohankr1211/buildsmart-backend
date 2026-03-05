package com.buildsmart.dto;

import com.buildsmart.entity.ApprovalStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

public class AdminDtos {

    @Data
    @Builder
    public static class CompanySummary {
        private Long id;
        private String companyName;
        private String ceoEmail;
        private ApprovalStatus status;
        private Instant createdAt;
    }

    @Data
    public static class CompanyIdPathVariable {
        @NotNull
        private Long id;
    }
}

