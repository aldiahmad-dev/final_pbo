package com.smartsubs.subtracker.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "sharing_members")
public class SharingMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY) // Menggunakan LAZY loading agar performa query lebih efisien
    @JoinColumn(name = "room_id", nullable = false)
    private SharingRoom sharingRoom;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "split_price", nullable = false)
    private Double splitPrice;

    @Column(nullable = false)
    private String status; // PENDING, ACCEPTED, REJECTED

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // --- 1. KONSTRUKTOR ---
    
    // Konstruktor Kosong (Wajib bagi JPA)
    public SharingMember() {
    }

    // Konstruktor Kustom untuk memudahkan pembuatan object saat user request join
    public SharingMember(SharingRoom sharingRoom, User user, Double splitPrice) {
        this.sharingRoom = sharingRoom;
        this.user = user;
        this.splitPrice = splitPrice;
    }

    // --- 2. JPA LIFECYCLE CALLBACKS ---
    
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = "PENDING"; // Otomatis berstatus PENDING jika belum diset manual
        }
    }

    // --- 3. GETTER DAN SETTER ---
    
    public Long getId() { 
        return id; 
    }
    
    public void setId(Long id) { 
        this.id = id; 
    }

    public SharingRoom getSharingRoom() { 
        return sharingRoom; 
    }
    
    public void setSharingRoom(SharingRoom sharingRoom) { 
        this.sharingRoom = sharingRoom; 
    }

    public User getUser() { 
        return user; 
    }
    
    public void setUser(User user) { 
        this.user = user; 
    }

    public Double getSplitPrice() { 
        return splitPrice; 
    }
    
    public void setSplitPrice(Double splitPrice) { 
        this.splitPrice = splitPrice; 
    }

    public String getStatus() { 
        return status; 
    }
    
    public void setStatus(String status) { 
        this.status = status; 
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}