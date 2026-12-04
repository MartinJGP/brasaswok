package com.brasaswok.service;

import com.brasaswok.dto.report.ManyToManyReportResponse;
import com.brasaswok.dto.report.ManyToManyReportResponse.CustomerDishBreakdown;
import com.brasaswok.dto.report.ManyToManyReportResponse.CustomerProductSummary;
import com.brasaswok.dto.report.ManyToManyReportResponse.OrderProductAssociationItem;
import com.brasaswok.dto.report.ManyToManyReportResponse.ProductOrderSummary;
import com.brasaswok.dto.report.ManyToManyReportResponse.SummaryStats;
import com.brasaswok.dto.report.SalesReportSnapshotRequest;
import com.brasaswok.dto.report.SalesReportSnapshotResponse;
import com.brasaswok.exception.BadRequestException;
import com.brasaswok.exception.ResourceNotFoundException;
import com.brasaswok.model.Category;
import com.brasaswok.model.Order;
import com.brasaswok.model.OrderItem;
import com.brasaswok.model.OrderStatus;
import com.brasaswok.model.Product;
import com.brasaswok.model.SalesReport;
import com.brasaswok.model.User;
import com.brasaswok.repository.CategoryRepository;
import com.brasaswok.repository.OrderItemRepository;
import com.brasaswok.repository.SalesReportRepository;
import com.brasaswok.repository.UserRepository;
import com.brasaswok.security.service.UserDetailsImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AdminReportService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final OrderItemRepository orderItemRepository;
    private final SalesReportRepository salesReportRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public AdminReportService(OrderItemRepository orderItemRepository,
                              SalesReportRepository salesReportRepository,
                              CategoryRepository categoryRepository,
                              UserRepository userRepository) {
        this.orderItemRepository = orderItemRepository;
        this.salesReportRepository = salesReportRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ManyToManyReportResponse getManyToManyReport(LocalDate startDate,
                                                        LocalDate endDate,
                                                        String status,
                                                        Long categoryId,
                                                        Long productId,
                                                        Long customerId,
                                                        boolean excludeCancelled) {
        List<OrderItem> filteredItems = findFilteredOrderItems(
                startDate, endDate, status, categoryId, productId, customerId, excludeCancelled);

        List<OrderProductAssociationItem> associations = filteredItems.stream()
                .map(this::toAssociationItem)
                .toList();

        long totalOrders = filteredItems.stream()
                .map(oi -> oi.getOrder().getId())
                .distinct()
                .count();

        long totalOrderItems = filteredItems.size();

        long totalDistinctProducts = filteredItems.stream()
                .map(oi -> oi.getProduct().getId())
                .distinct()
                .count();

        long totalDistinctCustomers = filteredItems.stream()
                .map(oi -> oi.getOrder().getCustomer().getId())
                .distinct()
                .count();

        long totalUnitsSold = filteredItems.stream()
                .mapToLong(oi -> oi.getQuantity() != null ? oi.getQuantity() : 0)
                .sum();

        BigDecimal totalRevenue = filteredItems.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal averageItemsPerOrder = totalOrders > 0
                ? BigDecimal.valueOf(totalUnitsSold).divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        SummaryStats summary = new SummaryStats(
                totalOrders,
                totalOrderItems,
                totalDistinctProducts,
                totalDistinctCustomers,
                totalUnitsSold,
                totalRevenue,
                averageItemsPerOrder
        );

        List<ProductOrderSummary> byProduct = buildProductOrderSummaries(filteredItems);
        List<CustomerProductSummary> byCustomer = buildCustomerProductSummaries(filteredItems);

        return new ManyToManyReportResponse(summary, associations, byProduct, byCustomer);
    }

    @Transactional(readOnly = true)
    public List<SalesReportSnapshotResponse> getSavedReports() {
        return salesReportRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toSnapshotResponse)
                .toList();
    }

    @Transactional
    public SalesReportSnapshotResponse createReportSnapshot(SalesReportSnapshotRequest request,
                                                            UserDetailsImpl adminDetails) {
        boolean excludeCancelled = Boolean.TRUE.equals(request.getExcludeCancelled());
        List<OrderItem> filteredItems = findFilteredOrderItems(
                request.getStartDate(),
                request.getEndDate(),
                request.getStatus(),
                request.getCategoryId(),
                request.getProductId(),
                request.getCustomerId(),
                excludeCancelled
        );

        Set<Order> matchedOrders = filteredItems.stream()
                .map(OrderItem::getOrder)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Set<Product> matchedProducts = filteredItems.stream()
                .map(OrderItem::getProduct)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        long totalUnitsSold = filteredItems.stream()
                .mapToLong(oi -> oi.getQuantity() != null ? oi.getQuantity() : 0)
                .sum();

        BigDecimal totalRevenue = filteredItems.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        String categoryName = "Todas";
        if (request.getCategoryId() != null) {
            categoryName = categoryRepository.findById(request.getCategoryId())
                    .map(Category::getName)
                    .orElse("Categoría #" + request.getCategoryId());
        }

        User adminUser = adminDetails != null
                ? userRepository.findById(adminDetails.getId()).orElse(null)
                : null;

        SalesReport snapshot = new SalesReport();
        snapshot.setReportCode(generateUniqueReportCode());
        snapshot.setTitle(request.getTitle().trim());
        snapshot.setDateFrom(request.getStartDate());
        snapshot.setDateTo(request.getEndDate());
        snapshot.setStatusFilter(request.getStatus() != null && !request.getStatus().isBlank()
                ? request.getStatus().toUpperCase()
                : (excludeCancelled ? "ACTIVOS_Y_ENTREGADOS" : "TODOS"));
        snapshot.setCategoryName(categoryName);
        snapshot.setTotalOrders(matchedOrders.size());
        snapshot.setTotalDistinctProducts(matchedProducts.size());
        snapshot.setTotalUnitsSold(totalUnitsSold);
        snapshot.setTotalRevenue(totalRevenue);
        snapshot.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);
        snapshot.setGeneratedBy(adminUser);
        snapshot.setOrders(matchedOrders);
        snapshot.setProducts(matchedProducts);

        SalesReport saved = salesReportRepository.save(snapshot);
        return toSnapshotResponse(saved);
    }

    @Transactional
    public void deleteReportSnapshot(Long reportId) {
        SalesReport report = salesReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Reporte no encontrado con id: " + reportId));
        report.getOrders().clear();
        report.getProducts().clear();
        salesReportRepository.delete(report);
    }

    private List<OrderItem> findFilteredOrderItems(LocalDate startDate,
                                                   LocalDate endDate,
                                                   String status,
                                                   Long categoryId,
                                                   Long productId,
                                                   Long customerId,
                                                   boolean excludeCancelled) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BadRequestException("La fecha final no puede ser anterior a la fecha inicial.");
        }

        OrderStatus targetStatus = parseStatusOrNull(status);
        LocalDateTime startDateTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = endDate != null ? endDate.atTime(LocalTime.MAX) : null;

        return orderItemRepository.findAllWithOrderCustomerAndProduct().stream()
                .filter(oi -> {
                    Order order = oi.getOrder();
                    Product product = oi.getProduct();
                    LocalDateTime createdAt = order.getCreatedAt();

                    if (startDateTime != null && (createdAt == null || createdAt.isBefore(startDateTime))) {
                        return false;
                    }
                    if (endDateTime != null && (createdAt == null || createdAt.isAfter(endDateTime))) {
                        return false;
                    }
                    if (targetStatus != null && order.getStatus() != targetStatus) {
                        return false;
                    }
                    if (targetStatus == null && excludeCancelled && order.getStatus() == OrderStatus.CANCELADO) {
                        return false;
                    }
                    if (categoryId != null && (product.getCategory() == null || !categoryId.equals(product.getCategory().getId()))) {
                        return false;
                    }
                    if (productId != null && !productId.equals(product.getId())) {
                        return false;
                    }
                    if (customerId != null && !customerId.equals(order.getCustomer().getId())) {
                        return false;
                    }
                    return true;
                })
                .toList();
    }

    private OrderStatus parseStatusOrNull(String status) {
        if (status == null || status.isBlank() || "TODOS".equalsIgnoreCase(status) || "VALIDOS".equalsIgnoreCase(status)) {
            return null;
        }
        try {
            return OrderStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Estado de pedido inválido para filtro de reporte: " + status);
        }
    }

    private List<ProductOrderSummary> buildProductOrderSummaries(List<OrderItem> items) {
        Map<Long, List<OrderItem>> grouped = items.stream()
                .collect(Collectors.groupingBy(oi -> oi.getProduct().getId()));

        return grouped.values().stream()
                .map(group -> {
                    OrderItem first = group.get(0);
                    Product product = first.getProduct();
                    String categoryName = product.getCategory() != null ? product.getCategory().getName() : "General";

                    List<String> orderNumbers = group.stream()
                            .map(oi -> oi.getOrder().getOrderNumber())
                            .distinct()
                            .toList();

                    List<String> customerNames = group.stream()
                            .map(oi -> oi.getOrder().getCustomer().getFullName())
                            .distinct()
                            .toList();

                    long totalUnits = group.stream()
                            .mapToLong(oi -> oi.getQuantity() != null ? oi.getQuantity() : 0)
                            .sum();

                    BigDecimal totalRevenue = group.stream()
                            .map(OrderItem::getSubtotal)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    return new ProductOrderSummary(
                            product.getId(),
                            first.getProductName(),
                            categoryName,
                            orderNumbers.size(),
                            customerNames.size(),
                            totalUnits,
                            totalRevenue,
                            orderNumbers,
                            customerNames
                    );
                })
                .sorted(Comparator.comparingLong(ProductOrderSummary::getTotalUnits).reversed())
                .toList();
    }

    private List<CustomerProductSummary> buildCustomerProductSummaries(List<OrderItem> items) {
        Map<Long, List<OrderItem>> byCustomer = items.stream()
                .collect(Collectors.groupingBy(oi -> oi.getOrder().getCustomer().getId()));

        return byCustomer.values().stream()
                .map(group -> {
                    User customer = group.get(0).getOrder().getCustomer();

                    long ordersCount = group.stream()
                            .map(oi -> oi.getOrder().getId())
                            .distinct()
                            .count();

                    long totalUnits = group.stream()
                            .mapToLong(oi -> oi.getQuantity() != null ? oi.getQuantity() : 0)
                            .sum();

                    BigDecimal totalSpent = group.stream()
                            .map(OrderItem::getSubtotal)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    Map<Long, List<OrderItem>> byDish = group.stream()
                            .collect(Collectors.groupingBy(oi -> oi.getProduct().getId()));

                    List<CustomerDishBreakdown> dishesBreakdown = byDish.values().stream()
                            .map(dishItems -> {
                                OrderItem first = dishItems.get(0);
                                String catName = first.getProduct().getCategory() != null
                                        ? first.getProduct().getCategory().getName()
                                        : "General";
                                long qty = dishItems.stream()
                                        .mapToLong(oi -> oi.getQuantity() != null ? oi.getQuantity() : 0)
                                        .sum();
                                BigDecimal rev = dishItems.stream()
                                        .map(OrderItem::getSubtotal)
                                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                                return new CustomerDishBreakdown(
                                        first.getProduct().getId(),
                                        first.getProductName(),
                                        catName,
                                        qty,
                                        rev
                                );
                            })
                            .sorted(Comparator.comparingLong(CustomerDishBreakdown::getQuantity).reversed())
                            .toList();

                    return new CustomerProductSummary(
                            customer.getId(),
                            customer.getFullName(),
                            customer.getUsername(),
                            ordersCount,
                            dishesBreakdown.size(),
                            totalUnits,
                            totalSpent,
                            dishesBreakdown
                    );
                })
                .sorted(Comparator.comparing(CustomerProductSummary::getTotalSpent).reversed())
                .toList();
    }

    private OrderProductAssociationItem toAssociationItem(OrderItem oi) {
        Order order = oi.getOrder();
        User customer = order.getCustomer();
        Product product = oi.getProduct();
        Category category = product.getCategory();

        return new OrderProductAssociationItem(
                oi.getId(),
                order.getId(),
                order.getOrderNumber(),
                order.getCreatedAt(),
                order.getStatus().name(),
                order.getPaymentMethod().name(),
                customer.getId(),
                customer.getFullName(),
                customer.getUsername(),
                product.getId(),
                oi.getProductName(),
                category != null ? category.getId() : null,
                category != null ? category.getName() : "General",
                oi.getQuantity(),
                oi.getUnitPrice(),
                oi.getSubtotal(),
                oi.getNotes()
        );
    }

    private SalesReportSnapshotResponse toSnapshotResponse(SalesReport report) {
        List<String> orderNumbers = report.getOrders().stream()
                .map(Order::getOrderNumber)
                .sorted()
                .toList();

        List<String> productNames = report.getProducts().stream()
                .map(Product::getName)
                .sorted()
                .toList();

        String generatedBy = report.getGeneratedBy() != null
                ? report.getGeneratedBy().getUsername()
                : "admin";

        return new SalesReportSnapshotResponse(
                report.getId(),
                report.getReportCode(),
                report.getTitle(),
                report.getDateFrom(),
                report.getDateTo(),
                report.getStatusFilter(),
                report.getCategoryName(),
                report.getTotalOrders(),
                report.getTotalDistinctProducts(),
                report.getTotalUnitsSold(),
                report.getTotalRevenue(),
                report.getNotes(),
                generatedBy,
                report.getCreatedAt(),
                orderNumbers,
                productNames
        );
    }

    private String generateUniqueReportCode() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        for (int attempt = 0; attempt < 10; attempt++) {
            int rand = SECURE_RANDOM.nextInt(9000) + 1000;
            String candidate = "REP-" + datePart + "-" + rand;
            if (!salesReportRepository.existsByReportCode(candidate)) {
                return candidate;
            }
        }
        return "REP-" + System.currentTimeMillis();
    }
}
