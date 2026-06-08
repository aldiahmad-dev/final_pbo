package com.smartsubs.subtracker.repository;

import com.smartsubs.subtracker.model.ServiceCatalog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ServiceCatalogRepository extends JpaRepository<ServiceCatalog, Long> {
    // Fungsi bantuan untuk mencari atau menghapus berdasarkan nama aplikasi
    Optional<ServiceCatalog> findByNameIgnoreCase(String name);
    void deleteByNameIgnoreCase(String name);
}