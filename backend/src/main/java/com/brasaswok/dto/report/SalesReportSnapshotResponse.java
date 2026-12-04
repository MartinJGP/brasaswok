package com.brasaswok.dto.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class SalesReportSnapshotResponse {

    private Long id;
    private String reportCode;
    private String title;
    private LocalDate dateFrom;
    private LocalDate dateTo;
    private String statusFilter;
    private String categoryName;
    private Integer totalOrders;
    private Integer totalDistinctProducts;
    private Long totalUnitsSold;
    private BigDecimal totalRevenue;
    private String notes;
    private String generatedByUsername;
    private LocalDateTime createdAt;
    private List<String> orderNumbers;
    private List<String> productNames;

    public SalesReportSnapshotResponse() {
    }

    public SalesReportSnapshotResponse(Long id, String reportCode, String title,
                                       LocalDate dateFrom, LocalDate dateTo,
                                       String statusFilter, String categoryName,
                                       Integer totalOrders, Integer totalDistinctProducts,
                                       Long totalUnitsSold, BigDecimal totalRevenue,
                                       String notes, String generatedByUsername,
                                       LocalDateTime createdAt,
                                       List<String> orderNumbers, List<String> productNames) {
        this.id = id;
        this.reportCode = reportCode;
        this.title = title;
        this.dateFrom = dateFrom;
        this.dateTo = dateTo;
        this.statusFilter = statusFilter;
        this.categoryName = categoryName;
        this.totalOrders = totalOrders;
        this.totalDistinctProducts = totalDistinctProducts;
        this.totalUnitsSold = totalUnitsSold;
        this.totalRevenue = totalRevenue;
        this.notes = notes;
        this.generatedByUsername = generatedByUsername;
        this.createdAt = createdAt;
        this.orderNumbers = orderNumbers;
        this.productNames = productNames;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getReportCode() { return reportCode; }
    public void setReportCode(String reportCode) { this.reportCode = reportCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public LocalDate getDateFrom() { return dateFrom; }
    public void setDateFrom(LocalDate dateFrom) { this.dateFrom = dateFrom; }
    public LocalDate getDateTo() { return dateTo; }
    public void setDateTo(LocalDate dateTo) { this.dateTo = dateTo; }
    public String getStatusFilter() { return statusFilter; }
    public void setStatusFilter(String statusFilter) { this.statusFilter = statusFilter; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public Integer getTotalOrders() { return totalOrders; }
    public void setTotalOrders(Integer totalOrders) { this.totalOrders = totalOrders; }
    public Integer getTotalDistinctProducts() { return totalDistinctProducts; }
    public void setTotalDistinctProducts(Integer totalDistinctProducts) { this.totalDistinctProducts = totalDistinctProducts; }
    public Long getTotalUnitsSold() { return totalUnitsSold; }
    public void setTotalUnitsSold(Long totalUnitsSold) { this.totalUnitsSold = totalUnitsSold; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getGeneratedByUsername() { return generatedByUsername; }
    public void setGeneratedByUsername(String generatedByUsername) { this.generatedByUsername = generatedByUsername; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<String> getOrderNumbers() { return orderNumbers; }
    public void setOrderNumbers(List<String> orderNumbers) { this.orderNumbers = orderNumbers; }
    public List<String> getProductNames() { return productNames; }
    public void setProductNames(List<String> productNames) { this.productNames = productNames; }
}
