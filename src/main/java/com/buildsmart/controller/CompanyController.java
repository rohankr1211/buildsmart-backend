package com.buildsmart.controller;

import com.buildsmart.dto.CompanyDtos;
import com.buildsmart.service.CompanyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/company")
@Tag(name = "Company", description = "Company operations such as bulk user upload")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @PostMapping(path = "/upload-users/{companyId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload employee CSV", description = "CEO uploads a CSV of employees for their company.")
    public ResponseEntity<CompanyDtos.CsvUploadSummary> uploadUsers(
            @PathVariable @NotNull Long companyId,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(companyService.uploadEmployeeCsv(companyId, file));
    }
}

