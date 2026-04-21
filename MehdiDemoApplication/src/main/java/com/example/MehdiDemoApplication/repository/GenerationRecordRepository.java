package com.example.MehdiDemoApplication.repository;

import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.GenerationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GenerationRecordRepository extends JpaRepository<GenerationRecord, Long> {
    List<GenerationRecord> findByUserOrderByCreatedAtDesc(AppUser user);
    List<GenerationRecord> findByGuestTokenOrderByCreatedAtDesc(String guestToken);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update GenerationRecord g set g.user = null where g.user.id = :userId")
    int clearUserReference(@Param("userId") Long userId);
}
