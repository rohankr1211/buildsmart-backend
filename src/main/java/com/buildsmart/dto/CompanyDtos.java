package com.buildsmart.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

public class CompanyDtos {

    @Data
    @Builder
    public static class CsvUploadSummary {
        private int totalRows;
        private int createdUsers;
        private int skippedDuplicates;
        private int invalidRows;
        private java.util.List<String> errors;
    }

    @Data
    public static class CompanyIdRequest {
        @NotNull
        private Long companyId;
    }
}

