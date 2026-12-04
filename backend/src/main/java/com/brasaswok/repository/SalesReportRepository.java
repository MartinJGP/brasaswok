package com.brasaswok.repository;

import com.brasaswok.model.SalesReport;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SalesReportRepository extends JpaRepository<SalesReport, Long> {

    @EntityGraph(attributePaths = {"generatedBy", "orders", "products"})
    List<SalesReport> findAllByOrderByCreatedAtDesc();

    Optional<SalesReport> findByReportCode(String reportCode);

    boolean existsByReportCode(String reportCode);
}
