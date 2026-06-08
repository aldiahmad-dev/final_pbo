package com.smartsubs.subtracker.repository;

import com.smartsubs.subtracker.model.SharingMember;
import com.smartsubs.subtracker.model.SharingRoom;
import com.smartsubs.subtracker.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface SharingMemberRepository extends JpaRepository<SharingMember, Long> {
    
    // 1. Mencari member berdasarkan room dan status spesifik (misal: 'ACCEPTED')
    List<SharingMember> findBySharingRoomAndStatus(SharingRoom sharingRoom, String status);
    
    // 2. Mencari seluruh member dalam satu room tanpa memandang status
    List<SharingMember> findBySharingRoom(SharingRoom sharingRoom);
    
    // 3. Mencari data join spesifik seorang user di grup tertentu (Cek double-join)
    Optional<SharingMember> findBySharingRoomAndUser(SharingRoom sharingRoom, User user);

    /**
     * 4. MENGAMBIL PERMINTAAN JOIN YANG 'PENDING' UNTUK OWNER LAPAK
     * Menggunakan HQL JOIN eksplisit guna menghindari SemanticException / UnknownPathException.
     */
    @Query("SELECT sm FROM SharingMember sm " +
           "JOIN sm.sharingRoom sr " +
           "JOIN sr.subscription sub " +
           "WHERE sub.user = :owner AND sm.status = 'PENDING'")
    List<SharingMember> findPendingRequestsForOwner(@Param("owner") User owner);

    /**
     * 5. METHOD SOLUSI UNTUK MAINCONTROLLER (BARIS 306)
     * Menggantikan method otomatis Spring yang terlalu panjang dan merusak kompilasi aplikasi.
     */
    @Query("SELECT sm FROM SharingMember sm " +
           "JOIN sm.sharingRoom sr " +
           "JOIN sr.subscription sub " +
           "WHERE sub.user = :owner AND sm.status = :status")
    List<SharingMember> findByRoomOwnerAndStatus(@Param("owner") User owner, @Param("status") String status);

    // 6. Menghitung jumlah slot yang benar-benar sudah terisi ('ACCEPTED')
    long countBySharingRoomAndStatus(SharingRoom sharingRoom, String status);

    // 7. Otomatis hapus data member jika akun user dihapus dari sistem
    @Transactional
    void deleteByUser(User user);
    
    // 8. Menghapus member dari room tertentu (Fitur kick atau jika join request ditolak)
    @Transactional
    void deleteBySharingRoomAndUser(SharingRoom sharingRoom, User user);
}