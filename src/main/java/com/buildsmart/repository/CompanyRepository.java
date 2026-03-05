package com.buildsmart.repository;

import com.buildsmart.entity.ApprovalStatus;
import com.buildsmart.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    List<Company> findByStatus(ApprovalStatus status);

    Optional<Company> findByCompanyName(String companyName);
}

