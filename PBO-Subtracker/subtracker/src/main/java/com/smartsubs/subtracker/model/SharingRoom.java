package com.smartsubs.subtracker.model;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "sharing_rooms")
public class SharingRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "subscription_id", nullable = false)
    private Subscription subscription;

    @Column(name = "max_slots", nullable = false)
    private Integer maxSlots;

    @Column(nullable = false)
    private String status; // ACTIVE, FULL, INACTIVE

    @OneToMany(mappedBy = "sharingRoom", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SharingMember> members;

    // --- Getter dan Setter ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Subscription getSubscription() { return subscription; }
    public void setSubscription(Subscription subscription) { this.subscription = subscription; }

    public Integer getMaxSlots() { return maxSlots; }
    public void setMaxSlots(Integer maxSlots) { this.maxSlots = maxSlots; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public List<SharingMember> getMembers() { return members; }
    public void setMembers(List<SharingMember> members) { this.members = members; }
}