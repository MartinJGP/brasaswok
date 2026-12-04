package com.brasaswok.dto.report;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class SalesReportSnapshotRequest {

    @NotBlank(message = "El título del reporte es requerido")
    @Size(max = 120, message = "El título no puede exceder 120 caracteres")
    private String title;

    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private Long categoryId;
    private Long productId;
    private Long customerId;
    private Boolean excludeCancelled = true;

    @Size(max = 500, message = "Las notas no pueden exceder 500 caracteres")
    private String notes;

    public SalesReportSnapshotRequest() {
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public Boolean getExcludeCancelled() { return excludeCancelled; }
    public void setExcludeCancelled(Boolean excludeCancelled) { this.excludeCancelled = excludeCancelled; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
