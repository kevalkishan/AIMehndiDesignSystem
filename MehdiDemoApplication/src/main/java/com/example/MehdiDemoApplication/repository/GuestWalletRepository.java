package com.example.MehdiDemoApplication.repository;

import com.example.MehdiDemoApplication.model.GuestWallet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GuestWalletRepository extends JpaRepository<GuestWallet, Long> {
    Optional<GuestWallet> findByGuestId(String guestId);
}
