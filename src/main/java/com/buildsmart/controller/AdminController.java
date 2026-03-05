package com.buildsmart.controller;

import com.buildsmart.dto.AdminDtos;
import com.buildsmart.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin")
@Tag(name = "Admin", description = "Platform admin operations")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/pending-companies")
    @Operation(summary = "List pending companies", description = "View companies that are awaiting approval.")
    public ResponseEntity<List<AdminDtos.CompanySummary>> getPendingCompanies() {
        return ResponseEntity.ok(adminService.getPendingCompanies());
    }

    @PostMapping("/approve-company/{companyId}")
    @Operation(summary = "Approve company", description = "Approve a company by id.")
    public ResponseEntity<Void> approveCompany(@PathVariable Long companyId) {
        adminService.approveCompany(companyId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/reject-company/{companyId}")
    @Operation(summary = "Reject company", description = "Reject a company by id.")
    public ResponseEntity<Void> rejectCompany(@PathVariable Long companyId) {
        adminService.rejectCompany(companyId);
        return ResponseEntity.ok().build();
    }
}

