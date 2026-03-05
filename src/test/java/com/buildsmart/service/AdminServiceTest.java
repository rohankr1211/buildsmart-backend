package com.buildsmart.service;

import com.buildsmart.entity.ApprovalStatus;
import com.buildsmart.entity.Company;
import com.buildsmart.exception.NotFoundException;
import com.buildsmart.repository.CompanyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

class AdminServiceTest {

    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AdminService adminService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void approveCompany_updatesStatus() {
        Company company = Company.builder()
                .id(1L)
                .status(ApprovalStatus.PENDING_APPROVAL)
                .build();
        given(companyRepository.findById(1L)).willReturn(Optional.of(company));

        adminService.approveCompany(1L);

        verify(companyRepository).save(company);
    }

    @Test
    void approveCompany_throwsWhenNotFound() {
        given(companyRepository.findById(anyLong())).willReturn(Optional.empty());
        assertThatThrownBy(() -> adminService.approveCompany(1L))
                .isInstanceOf(NotFoundException.class);
    }
}

