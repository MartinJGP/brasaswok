package com.brasaswok.controller;

import com.brasaswok.dto.report.ManyToManyReportResponse;
import com.brasaswok.dto.report.SalesReportSnapshotRequest;
import com.brasaswok.dto.report.SalesReportSnapshotResponse;
import com.brasaswok.security.service.UserDetailsImpl;
import com.brasaswok.service.AdminReportService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/reports")
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class AdminReportController {

    private final AdminReportService adminReportService;

    public AdminReportController(AdminReportService adminReportService) {
        this.adminReportService = adminReportService;
    }

    @GetMapping("/many-to-many")
    public ResponseEntity<ManyToManyReportResponse> getManyToManyReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false, defaultValue = "false") boolean excludeCancelled) {

        return ResponseEntity.ok(adminReportService.getManyToManyReport(
                startDate, endDate, status, categoryId, productId, customerId, excludeCancelled));
    }

    @GetMapping("/snapshots")
    public ResponseEntity<List<SalesReportSnapshotResponse>> getSavedReports() {
        return ResponseEntity.ok(adminReportService.getSavedReports());
    }

    @PostMapping("/snapshots")
    public ResponseEntity<SalesReportSnapshotResponse> createReportSnapshot(
            @Valid @RequestBody SalesReportSnapshotRequest request,
            @AuthenticationPrincipal UserDetailsImpl adminDetails) {

        SalesReportSnapshotResponse created = adminReportService.createReportSnapshot(request, adminDetails);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/snapshots/{id}")
    public ResponseEntity<Void> deleteReportSnapshot(@PathVariable Long id) {
        adminReportService.deleteReportSnapshot(id);
        return ResponseEntity.noContent().build();
    }
}
