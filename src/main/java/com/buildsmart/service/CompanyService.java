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
import com.buildsmart.service.AuditLogService;
import com.buildsmart.util.PasswordGenerator;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class CompanyService {

    private static final Pattern SIMPLE_EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public CompanyService(CompanyRepository companyRepository,
                          UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          AuditLogService auditLogService) {
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    public CompanyDtos.CsvUploadSummary uploadEmployeeCsv(Long companyId, MultipartFile file) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new NotFoundException("Company not found with id: " + companyId));

        if (company.getStatus() != ApprovalStatus.APPROVED) {
            throw new CompanyNotApprovedException("Company must be approved before uploading employees");
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new InvalidCsvException("Authenticated CEO not found");
        }

        String actorEmail = authentication.getName();
        User actingUser = userRepository.findByEmail(actorEmail)
                .orElseThrow(() -> new NotFoundException("Authenticated user not found: " + actorEmail));

        if (actingUser.getCompany() == null || !actingUser.getCompany().getId().equals(companyId)) {
            throw new CompanyNotApprovedException("You are not allowed to upload users for another company");
        }

        validateCsvFile(file);

        int totalRows = 0;
        int createdUsers = 0;
        int skippedDuplicates = 0;
        int invalidRows = 0;
        java.util.List<String> errors = new java.util.ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
             CSVParser parser = CSVFormat.DEFAULT
                     .withFirstRecordAsHeader()
                     .withTrim()
                     .parse(reader)) {

            for (CSVRecord record : parser) {
                totalRows++;
                if (totalRows > 5000) {
                    errors.add("Maximum row limit (5000) exceeded");
                    break;
                }

                String email = record.get("email");
                String roleStr = record.get("role");

                if (email == null || email.isBlank()) {
                    invalidRows++;
                    errors.add("Row " + record.getRecordNumber() + ": email is required");
                    continue;
                }
                if (roleStr == null || roleStr.isBlank()) {
                    invalidRows++;
                    errors.add("Row " + record.getRecordNumber() + ": role is required");
                    continue;
                }
                if (!isValidEmail(email)) {
                    invalidRows++;
                    errors.add("Row " + record.getRecordNumber() + ": invalid email format");
                    continue;
                }

                Optional<User> existing = userRepository.findByEmail(email);
                if (existing.isPresent()) {
                    skippedDuplicates++;
                    errors.add("Row " + record.getRecordNumber() + ": duplicate email, skipped");
                    continue;
                }

                Role role;
                try {
                    role = Role.valueOf(roleStr.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ex) {
                    invalidRows++;
                    errors.add("Row " + record.getRecordNumber() + ": invalid role '" + roleStr + "'");
                    continue;
                }

                String tempPassword = PasswordGenerator.generateTemporaryPassword();
                String encodedPassword = passwordEncoder.encode(tempPassword);

                User user = User.builder()
                        .email(email)
                        .password(encodedPassword)
                        .role(role)
                        .company(company)
                        .active(true)
                        .firstLogin(true)
                        .build();

                userRepository.save(user);
                createdUsers++;
            }
        } catch (IOException e) {
            throw new InvalidCsvException("Failed to read CSV file", e);
        }

        return CompanyDtos.CsvUploadSummary.builder()
                .totalRows(totalRows)
                .createdUsers(createdUsers)
                .skippedDuplicates(skippedDuplicates)
                .invalidRows(invalidRows)
                .errors(errors)
                .build();
    }

    private boolean isValidEmail(String email) {
        return email != null && SIMPLE_EMAIL_PATTERN.matcher(email).matches();
    }

    private void validateCsvFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidCsvException("CSV file must not be empty");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new InvalidCsvException("File must be a CSV");
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
             CSVParser parser = CSVFormat.DEFAULT
                     .withFirstRecordAsHeader()
                     .withTrim()
                     .parse(reader)) {

            if (!parser.getHeaderMap().containsKey("email") || !parser.getHeaderMap().containsKey("role")) {
                throw new InvalidCsvException("CSV must contain 'email' and 'role' headers");
            }
        } catch (IOException e) {
            throw new InvalidCsvException("Failed to read CSV headers", e);
        }
    }
}

