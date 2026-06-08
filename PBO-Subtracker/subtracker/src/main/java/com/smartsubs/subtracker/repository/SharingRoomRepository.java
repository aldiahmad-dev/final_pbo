package com.smartsubs.subtracker.repository;

import com.smartsubs.subtracker.model.SharingRoom;
import com.smartsubs.subtracker.model.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository; // Pastikan import ini ada

import java.util.Optional;

@Repository // ANOTASI INI WAJIB ADA
public interface SharingRoomRepository extends JpaRepository<SharingRoom, Long> {
    
    // Mencari grup sharing berdasarkan data langganan asal
    Optional<SharingRoom> findBySubscription(Subscription subscription);
}