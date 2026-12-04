package com.brasaswok.repository;

import com.brasaswok.model.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    @Query("""
            SELECT oi FROM OrderItem oi
            JOIN FETCH oi.order o
            JOIN FETCH o.customer u
            JOIN FETCH oi.product p
            JOIN FETCH p.category c
            ORDER BY o.createdAt DESC, oi.id DESC
            """)
    List<OrderItem> findAllWithOrderCustomerAndProduct();
}
