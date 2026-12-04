package com.brasaswok.repository;

import com.brasaswok.model.SalesReport;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SalesReportRepository extends JpaRepository<SalesReport, Long> {

    @EntityGraph(attributePaths = {"generatedBy", "orders", "products"})
    List<SalesReport> findAllByOrderByCreatedAtDesc();

    boolean existsByReportCode(String reportCode);
}
