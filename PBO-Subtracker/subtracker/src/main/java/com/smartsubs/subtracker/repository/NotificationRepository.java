package com.smartsubs.subtracker.repository;

import com.smartsubs.subtracker.model.Notification;
import com.smartsubs.subtracker.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // Ambil semua notifikasi milik user, terbaru di atas
    List<Notification> findByUserOrderByCreatedAtDesc(User user);

    // Ambil hanya yang belum dibaca
    List<Notification> findByUserAndReadFalseOrderByCreatedAtDesc(User user);

    // Hitung jumlah yang belum dibaca (untuk badge)
    long countByUserAndReadFalse(User user);

    // Tandai semua notifikasi user sebagai sudah dibaca
    @Modifying
    @Transactional
    @Query("UPDATE Notification n SET n.read = true WHERE n.user = :user AND n.read = false")
    void markAllAsRead(@Param("user") User user);
}