package com.brasaswok.dto.report;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ManyToManyReportResponse {

    private SummaryStats summary;
    private List<OrderProductAssociationItem> associations;
    private List<ProductOrderSummary> byProduct;
    private List<CustomerProductSummary> byCustomer;

    public ManyToManyReportResponse() {
    }

    public ManyToManyReportResponse(SummaryStats summary,
                                    List<OrderProductAssociationItem> associations,
                                    List<ProductOrderSummary> byProduct,
                                    List<CustomerProductSummary> byCustomer) {
        this.summary = summary;
        this.associations = associations;
        this.byProduct = byProduct;
        this.byCustomer = byCustomer;
    }

    public SummaryStats getSummary() {
        return summary;
    }

    public void setSummary(SummaryStats summary) {
        this.summary = summary;
    }

    public List<OrderProductAssociationItem> getAssociations() {
        return associations;
    }

    public void setAssociations(List<OrderProductAssociationItem> associations) {
        this.associations = associations;
    }

    public List<ProductOrderSummary> getByProduct() {
        return byProduct;
    }

    public void setByProduct(List<ProductOrderSummary> byProduct) {
        this.byProduct = byProduct;
    }

    public List<CustomerProductSummary> getByCustomer() {
        return byCustomer;
    }

    public void setByCustomer(List<CustomerProductSummary> byCustomer) {
        this.byCustomer = byCustomer;
    }

    public static class SummaryStats {
        private long totalOrders;
        private long totalOrderItems;
        private long totalDistinctProducts;
        private long totalDistinctCustomers;
        private long totalUnitsSold;
        private BigDecimal totalRevenue;
        private BigDecimal averageItemsPerOrder;

        public SummaryStats() {
        }

        public SummaryStats(long totalOrders, long totalOrderItems, long totalDistinctProducts,
                            long totalDistinctCustomers, long totalUnitsSold,
                            BigDecimal totalRevenue, BigDecimal averageItemsPerOrder) {
            this.totalOrders = totalOrders;
            this.totalOrderItems = totalOrderItems;
            this.totalDistinctProducts = totalDistinctProducts;
            this.totalDistinctCustomers = totalDistinctCustomers;
            this.totalUnitsSold = totalUnitsSold;
            this.totalRevenue = totalRevenue;
            this.averageItemsPerOrder = averageItemsPerOrder;
        }

        public long getTotalOrders() {
            return totalOrders;
        }

        public void setTotalOrders(long totalOrders) {
            this.totalOrders = totalOrders;
        }

        public long getTotalOrderItems() {
            return totalOrderItems;
        }

        public void setTotalOrderItems(long totalOrderItems) {
            this.totalOrderItems = totalOrderItems;
        }

        public long getTotalDistinctProducts() {
            return totalDistinctProducts;
        }

        public void setTotalDistinctProducts(long totalDistinctProducts) {
            this.totalDistinctProducts = totalDistinctProducts;
        }

        public long getTotalDistinctCustomers() {
            return totalDistinctCustomers;
        }

        public void setTotalDistinctCustomers(long totalDistinctCustomers) {
            this.totalDistinctCustomers = totalDistinctCustomers;
        }

        public long getTotalUnitsSold() {
            return totalUnitsSold;
        }

        public void setTotalUnitsSold(long totalUnitsSold) {
            this.totalUnitsSold = totalUnitsSold;
        }

        public BigDecimal getTotalRevenue() {
            return totalRevenue;
        }

        public void setTotalRevenue(BigDecimal totalRevenue) {
            this.totalRevenue = totalRevenue;
        }

        public BigDecimal getAverageItemsPerOrder() {
            return averageItemsPerOrder;
        }

        public void setAverageItemsPerOrder(BigDecimal averageItemsPerOrder) {
            this.averageItemsPerOrder = averageItemsPerOrder;
        }
    }

    public static class OrderProductAssociationItem {
        private Long orderItemId;
        private Long orderId;
        private String orderNumber;
        private LocalDateTime orderCreatedAt;
        private String orderStatus;
        private String paymentMethod;
        private Long customerId;
        private String customerName;
        private String customerUsername;
        private Long productId;
        private String productName;
        private Long categoryId;
        private String categoryName;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal subtotal;
        private String notes;

        public OrderProductAssociationItem() {
        }

        public OrderProductAssociationItem(Long orderItemId, Long orderId, String orderNumber,
                                           LocalDateTime orderCreatedAt, String orderStatus, String paymentMethod,
                                           Long customerId, String customerName, String customerUsername,
                                           Long productId, String productName, Long categoryId, String categoryName,
                                           Integer quantity, BigDecimal unitPrice, BigDecimal subtotal, String notes) {
            this.orderItemId = orderItemId;
            this.orderId = orderId;
            this.orderNumber = orderNumber;
            this.orderCreatedAt = orderCreatedAt;
            this.orderStatus = orderStatus;
            this.paymentMethod = paymentMethod;
            this.customerId = customerId;
            this.customerName = customerName;
            this.customerUsername = customerUsername;
            this.productId = productId;
            this.productName = productName;
            this.categoryId = categoryId;
            this.categoryName = categoryName;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
            this.subtotal = subtotal;
            this.notes = notes;
        }

        public Long getOrderItemId() { return orderItemId; }
        public void setOrderItemId(Long orderItemId) { this.orderItemId = orderItemId; }
        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public String getOrderNumber() { return orderNumber; }
        public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
        public LocalDateTime getOrderCreatedAt() { return orderCreatedAt; }
        public void setOrderCreatedAt(LocalDateTime orderCreatedAt) { this.orderCreatedAt = orderCreatedAt; }
        public String getOrderStatus() { return orderStatus; }
        public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }
        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
        public Long getCustomerId() { return customerId; }
        public void setCustomerId(Long customerId) { this.customerId = customerId; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public String getCustomerUsername() { return customerUsername; }
        public void setCustomerUsername(String customerUsername) { this.customerUsername = customerUsername; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
        public String getCategoryName() { return categoryName; }
        public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
        public BigDecimal getSubtotal() { return subtotal; }
        public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class ProductOrderSummary {
        private Long productId;
        private String productName;
        private String categoryName;
        private long ordersCount;
        private long distinctCustomersCount;
        private long totalUnits;
        private BigDecimal totalRevenue;
        private List<String> orderNumbers;
        private List<String> customerNames;

        public ProductOrderSummary() {
        }

        public ProductOrderSummary(Long productId, String productName, String categoryName,
                                   long ordersCount, long distinctCustomersCount, long totalUnits,
                                   BigDecimal totalRevenue, List<String> orderNumbers, List<String> customerNames) {
            this.productId = productId;
            this.productName = productName;
            this.categoryName = categoryName;
            this.ordersCount = ordersCount;
            this.distinctCustomersCount = distinctCustomersCount;
            this.totalUnits = totalUnits;
            this.totalRevenue = totalRevenue;
            this.orderNumbers = orderNumbers;
            this.customerNames = customerNames;
        }

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        public String getCategoryName() { return categoryName; }
        public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
        public long getOrdersCount() { return ordersCount; }
        public void setOrdersCount(long ordersCount) { this.ordersCount = ordersCount; }
        public long getDistinctCustomersCount() { return distinctCustomersCount; }
        public void setDistinctCustomersCount(long distinctCustomersCount) { this.distinctCustomersCount = distinctCustomersCount; }
        public long getTotalUnits() { return totalUnits; }
        public void setTotalUnits(long totalUnits) { this.totalUnits = totalUnits; }
        public BigDecimal getTotalRevenue() { return totalRevenue; }
        public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
        public List<String> getOrderNumbers() { return orderNumbers; }
        public void setOrderNumbers(List<String> orderNumbers) { this.orderNumbers = orderNumbers; }
        public List<String> getCustomerNames() { return customerNames; }
        public void setCustomerNames(List<String> customerNames) { this.customerNames = customerNames; }
    }

    public static class CustomerProductSummary {
        private Long customerId;
        private String customerName;
        private String customerUsername;
        private long ordersCount;
        private long distinctProductsCount;
        private long totalUnits;
        private BigDecimal totalSpent;
        private List<CustomerDishBreakdown> dishesBreakdown;

        public CustomerProductSummary() {
        }

        public CustomerProductSummary(Long customerId, String customerName, String customerUsername,
                                      long ordersCount, long distinctProductsCount, long totalUnits,
                                      BigDecimal totalSpent, List<CustomerDishBreakdown> dishesBreakdown) {
            this.customerId = customerId;
            this.customerName = customerName;
            this.customerUsername = customerUsername;
            this.ordersCount = ordersCount;
            this.distinctProductsCount = distinctProductsCount;
            this.totalUnits = totalUnits;
            this.totalSpent = totalSpent;
            this.dishesBreakdown = dishesBreakdown;
        }

        public Long getCustomerId() { return customerId; }
        public void setCustomerId(Long customerId) { this.customerId = customerId; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public String getCustomerUsername() { return customerUsername; }
        public void setCustomerUsername(String customerUsername) { this.customerUsername = customerUsername; }
        public long getOrdersCount() { return ordersCount; }
        public void setOrdersCount(long ordersCount) { this.ordersCount = ordersCount; }
        public long getDistinctProductsCount() { return distinctProductsCount; }
        public void setDistinctProductsCount(long distinctProductsCount) { this.distinctProductsCount = distinctProductsCount; }
        public long getTotalUnits() { return totalUnits; }
        public void setTotalUnits(long totalUnits) { this.totalUnits = totalUnits; }
        public BigDecimal getTotalSpent() { return totalSpent; }
        public void setTotalSpent(BigDecimal totalSpent) { this.totalSpent = totalSpent; }
        public List<CustomerDishBreakdown> getDishesBreakdown() { return dishesBreakdown; }
        public void setDishesBreakdown(List<CustomerDishBreakdown> dishesBreakdown) { this.dishesBreakdown = dishesBreakdown; }
    }

    public static class CustomerDishBreakdown {
        private Long productId;
        private String productName;
        private String categoryName;
        private long quantity;
        private BigDecimal totalRevenue;

        public CustomerDishBreakdown() {
        }

        public CustomerDishBreakdown(Long productId, String productName, String categoryName,
                                     long quantity, BigDecimal totalRevenue) {
            this.productId = productId;
            this.productName = productName;
            this.categoryName = categoryName;
            this.quantity = quantity;
            this.totalRevenue = totalRevenue;
        }

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        public String getCategoryName() { return categoryName; }
        public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
        public long getQuantity() { return quantity; }
        public void setQuantity(long quantity) { this.quantity = quantity; }
        public BigDecimal getTotalRevenue() { return totalRevenue; }
        public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
    }
}
