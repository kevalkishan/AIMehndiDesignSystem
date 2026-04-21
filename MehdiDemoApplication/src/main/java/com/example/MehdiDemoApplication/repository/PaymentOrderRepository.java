package com.example.MehdiDemoApplication.repository;

import com.example.MehdiDemoApplication.model.PaymentOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, Long> {
    Optional<PaymentOrder> findByOrderRef(String orderRef);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update PaymentOrder p set p.user = null where p.user.id = :userId")
    int clearUserReference(@Param("userId") Long userId);
}
