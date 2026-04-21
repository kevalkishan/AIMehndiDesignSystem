package com.example.MehdiDemoApplication.repository;

import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmailIgnoreCase(String email);
    Optional<AppUser> findFirstByRole(Role role);
}
