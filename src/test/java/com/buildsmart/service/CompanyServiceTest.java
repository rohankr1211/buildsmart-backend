package com.buildsmart.service;

import com.buildsmart.dto.CompanyDtos;
import com.buildsmart.entity.ApprovalStatus;
import com.buildsmart.entity.Company;
import com.buildsmart.entity.Role;
import com.buildsmart.entity.User;
import com.buildsmart.exception.CompanyNotApprovedException;
import com.buildsmart.exception.InvalidCsvException;
import com.buildsmart.exception.NotFoundException;
import com.buildsmart.repository.CompanyRepository;
import com.buildsmart.repository.UserRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

class CompanyServiceTest {

    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuditLogService auditLogService;

    @Mock
    private SecurityContext securityContext;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private CompanyService companyService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    void uploadEmployeeCsv_createsUsersAndSkipsDuplicates() throws Exception {
        Company company = Company.builder()
                .id(1L)
                .status(ApprovalStatus.APPROVED)
                .build();
        given(companyRepository.findById(1L)).willReturn(Optional.of(company));

        User ceo = User.builder()
                .id(10L)
                .email("ceo@acme.com")
                .company(company)
                .role(Role.CEO)
                .build();

        given(securityContext.getAuthentication()).willReturn(authentication);
        given(authentication.getName()).willReturn("ceo@acme.com");
        given(userRepository.findByEmail("ceo@acme.com")).willReturn(Optional.of(ceo));

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (CSVPrinter printer = new CSVPrinter(new OutputStreamWriter(baos, StandardCharsets.UTF_8),
                CSVFormat.DEFAULT.withHeader("email", "role"))) {
            printer.printRecord("user1@acme.com", "SITE_ENGINEER");
            printer.printRecord("user1@acme.com", "SITE_ENGINEER"); // duplicate
        }
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "employees.csv",
                "text/csv",
                baos.toByteArray()
        );

        given(userRepository.findByEmail("user1@acme.com"))
                .willReturn(Optional.empty())
                .willReturn(Optional.of(User.builder().build()));
        given(passwordEncoder.encode(any())).willReturn("encoded");

        CompanyDtos.CsvUploadSummary summary = companyService.uploadEmployeeCsv(1L, file);

        assertThat(summary.getTotalRows()).isEqualTo(2);
        assertThat(summary.getCreatedUsers()).isEqualTo(1);
        assertThat(summary.getSkippedDuplicates()).isEqualTo(1);
    }

    @Test
    void uploadEmployeeCsv_failsWhenCompanyNotApproved() {
        Company company = Company.builder()
                .id(1L)
                .status(ApprovalStatus.PENDING_APPROVAL)
                .build();
        given(companyRepository.findById(1L)).willReturn(Optional.of(company));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "employees.csv",
                "text/csv",
                "email,role".getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> companyService.uploadEmployeeCsv(1L, file))
                .isInstanceOf(CompanyNotApprovedException.class);
    }

    @Test
    void uploadEmployeeCsv_failsWhenCsvInvalid() {
        Company company = Company.builder()
                .id(1L)
                .status(ApprovalStatus.APPROVED)
                .build();
        given(companyRepository.findById(1L)).willReturn(Optional.of(company));

        given(securityContext.getAuthentication()).willReturn(authentication);
        given(authentication.getName()).willReturn("ceo@acme.com");
        User ceo = User.builder()
                .id(10L)
                .email("ceo@acme.com")
                .company(company)
                .role(Role.CEO)
                .build();
        given(userRepository.findByEmail("ceo@acme.com")).willReturn(Optional.of(ceo));

        MockMultipartFile file = new MockMultipartFile(
            "file",
            "employees.txt",
            "text/plain",
            "invalid".getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> companyService.uploadEmployeeCsv(1L, file))
                .isInstanceOf(InvalidCsvException.class);
    }
}

