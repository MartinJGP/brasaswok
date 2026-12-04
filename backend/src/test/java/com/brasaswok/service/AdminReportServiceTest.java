package com.brasaswok.service;

import com.brasaswok.dto.report.ManyToManyReportResponse;
import com.brasaswok.dto.report.SalesReportSnapshotRequest;
import com.brasaswok.dto.report.SalesReportSnapshotResponse;
import com.brasaswok.model.Category;
import com.brasaswok.model.Order;
import com.brasaswok.model.OrderItem;
import com.brasaswok.model.OrderStatus;
import com.brasaswok.model.PaymentMethod;
import com.brasaswok.model.Product;
import com.brasaswok.model.Role;
import com.brasaswok.model.SalesReport;
import com.brasaswok.model.User;
import com.brasaswok.repository.CategoryRepository;
import com.brasaswok.repository.OrderItemRepository;
import com.brasaswok.repository.SalesReportRepository;
import com.brasaswok.repository.UserRepository;
import com.brasaswok.security.service.UserDetailsImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminReportServiceTest {

    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private SalesReportRepository salesReportRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdminReportService adminReportService;

    private User admin;
    private User customer;
    private Category catBrasas;
    private Product pollo;
    private Product chaufa;
    private OrderItem item1;
    private OrderItem item2;
    private OrderItem cancelledItem;

    @BeforeEach
    void setUp() {
        admin = new User("admin", "admin@test.com", "pass", "Admin", "999", "San Borja", Role.ROLE_ADMIN);
        admin.setId(1L);

        customer = new User("carlos", "carlos@test.com", "pass", "Carlos Mendoza", "998", "San Isidro", Role.ROLE_CUSTOMER);
        customer.setId(2L);

        catBrasas = new Category("Brasas", "brasas", "Brasas", null, 1, true);
        catBrasas.setId(1L);

        pollo = new Product(catBrasas, "1 Pollo Brasa", "1-pollo", "Desc", new BigDecimal("70.00"), null, true);
        pollo.setId(10L);

        chaufa = new Product(catBrasas, "Chaufa Especial", "chaufa", "Desc", new BigDecimal("30.00"), null, true);
        chaufa.setId(11L);

        Order order1 = new Order("BW-101", customer, PaymentMethod.TARJETA, "Av. Lima", "998", null,
                new BigDecimal("100.00"), BigDecimal.ZERO, new BigDecimal("100.00"));
        order1.setId(100L);
        order1.setStatus(OrderStatus.ENTREGADO);
        order1.setCreatedAt(LocalDateTime.now());

        Order order2 = new Order("BW-102", customer, PaymentMethod.EFECTIVO, "Av. Lima", "998", null,
                new BigDecimal("70.00"), BigDecimal.ZERO, new BigDecimal("70.00"));
        order2.setId(101L);
        order2.setStatus(OrderStatus.CANCELADO);
        order2.setCreatedAt(LocalDateTime.now());

        item1 = new OrderItem(order1, pollo, pollo.getName(), 1, new BigDecimal("70.00"), new BigDecimal("70.00"), null);
        item1.setId(1000L);

        item2 = new OrderItem(order1, chaufa, chaufa.getName(), 1, new BigDecimal("30.00"), new BigDecimal("30.00"), null);
        item2.setId(1001L);

        cancelledItem = new OrderItem(order2, pollo, pollo.getName(), 1, new BigDecimal("70.00"), new BigDecimal("70.00"), null);
        cancelledItem.setId(1002L);
    }

    @Test
    void getManyToManyReport_shouldAggregateOrdersProductsAndCustomers() {
        when(orderItemRepository.findAllWithOrderCustomerAndProduct()).thenReturn(List.of(item1, item2, cancelledItem));

        ManyToManyReportResponse res = adminReportService.getManyToManyReport(
                null, null, null, null, null, null, true);

        assertThat(res.getSummary().getTotalOrders()).isEqualTo(1);
        assertThat(res.getSummary().getTotalOrderItems()).isEqualTo(2);
        assertThat(res.getSummary().getTotalDistinctProducts()).isEqualTo(2);
        assertThat(res.getSummary().getTotalRevenue()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(res.getByProduct()).hasSize(2);
        assertThat(res.getByCustomer()).hasSize(1);
        assertThat(res.getByCustomer().get(0).getDishesBreakdown()).hasSize(2);
    }

    @Test
    void createReportSnapshot_shouldPersistManyToManyOrdersAndProducts() {
        when(orderItemRepository.findAllWithOrderCustomerAndProduct()).thenReturn(List.of(item1, item2));
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(salesReportRepository.existsByReportCode(anyString())).thenReturn(false);
        when(salesReportRepository.save(any(SalesReport.class))).thenAnswer(inv -> {
            SalesReport r = inv.getArgument(0);
            r.setId(55L);
            r.setCreatedAt(LocalDateTime.now());
            return r;
        });

        SalesReportSnapshotRequest req = new SalesReportSnapshotRequest();
        req.setTitle("Cierre N:M Prueba");
        req.setExcludeCancelled(true);

        SalesReportSnapshotResponse saved = adminReportService.createReportSnapshot(req, UserDetailsImpl.build(admin));

        assertThat(saved.getId()).isEqualTo(55L);
        assertThat(saved.getTotalOrders()).isEqualTo(1);
        assertThat(saved.getTotalDistinctProducts()).isEqualTo(2);
        assertThat(saved.getOrderNumbers()).containsExactly("BW-101");
        assertThat(saved.getProductNames()).containsExactlyInAnyOrder("1 Pollo Brasa", "Chaufa Especial");
        verify(salesReportRepository).save(any(SalesReport.class));
    }
}
