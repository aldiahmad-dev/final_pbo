package com.smartsubs.subtracker.repository;

import com.smartsubs.subtracker.model.CartItem;
import com.smartsubs.subtracker.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    // Ambil semua item keranjang milik user tertentu berdasarkan tipe
    List<CartItem> findByUserAndItemType(User user, String itemType);

    // Ambil semua item keranjang milik user (semua tipe)
    List<CartItem> findByUser(User user);

    // Hapus semua item keranjang milik user (saat checkout atau clear)
    @Modifying
    @Transactional
    void deleteByUser(User user);

    // Hapus item spesifik milik user berdasarkan id
    @Modifying
    @Transactional
    void deleteByIdAndUser(Long id, User user);
}