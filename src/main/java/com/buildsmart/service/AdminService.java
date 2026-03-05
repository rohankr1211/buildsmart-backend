package com.buildsmart.service;

import com.buildsmart.dto.AdminDtos;
import com.buildsmart.entity.ApprovalStatus;
import com.buildsmart.entity.Company;
import com.buildsmart.exception.NotFoundException;
import com.buildsmart.repository.CompanyRepository;
import com.buildsmart.service.AuditLogService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final CompanyRepository companyRepository;
    private final AuditLogService auditLogService;

    public AdminService(CompanyRepository companyRepository, AuditLogService auditLogService) {
        this.companyRepository = companyRepository;
        this.auditLogService = auditLogService;
    }

    public List<AdminDtos.CompanySummary> getPendingCompanies() {
        return companyRepository.findByStatus(ApprovalStatus.PENDING_APPROVAL)
                .stream()
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    public void approveCompany(Long companyId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new NotFoundException("Company not found with id: " + companyId));
        company.setStatus(ApprovalStatus.APPROVED);
        companyRepository.save(company);

        String actor = getCurrentUserEmail();
        auditLogService.log(
                "COMPANY_APPROVED",
                actor,
                "COMPANY",
                company.getId(),
                "Company approved"
        );
    }

    public void rejectCompany(Long companyId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new NotFoundException("Company not found with id: " + companyId));
        company.setStatus(ApprovalStatus.REJECTED);
        companyRepository.save(company);

        String actor = getCurrentUserEmail();
        auditLogService.log(
                "COMPANY_REJECTED",
                actor,
                "COMPANY",
                company.getId(),
                "Company rejected"
        );
    }

    private AdminDtos.CompanySummary toSummary(Company company) {
        return AdminDtos.CompanySummary.builder()
                .id(company.getId())
                .companyName(company.getCompanyName())
                .ceoEmail(company.getCeoEmail())
                .status(company.getStatus())
                .createdAt(company.getCreatedAt())
                .build();
    }

    private String getCurrentUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null ? authentication.getName() : "system";
    }
}

