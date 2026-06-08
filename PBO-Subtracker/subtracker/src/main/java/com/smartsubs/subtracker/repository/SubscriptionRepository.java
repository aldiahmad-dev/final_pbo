package com.smartsubs.subtracker.repository;

import com.smartsubs.subtracker.model.Subscription;
import com.smartsubs.subtracker.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
    
    List<Subscription> findByUser(User user);
    
    // BARIS INI WAJIB ADA AGAR MAINCONTROLLER LINE 184 TIDAK ERROR NULL/UNDEFINED
    @Transactional
    @Modifying
    void deleteByUser(User user);
}