package com.smartsubs.subtracker.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "service_catalogs")
public class ServiceCatalog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String imageUrl;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "service_plans", joinColumns = @JoinColumn(name = "catalog_id"))
    private List<Plan> plans = new ArrayList<>();

    // Constructor Kosong (Wajib untuk JPA)
    public ServiceCatalog() {}

    public ServiceCatalog(String name, String imageUrl, List<Plan> plans) {
        this.name = name;
        this.imageUrl = imageUrl;
        this.plans = plans;
    }

    // Getter dan Setter
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public List<Plan> getPlans() { return plans; }
    public void setPlans(List<Plan> plans) { this.plans = plans; }

    // Embeddable Class untuk Plan Paket
    @Embeddable
    public static class Plan {
        private String level;
        private double price;
        private int days;

        public Plan() {}

        public Plan(String level, double price, int days) {
            this.level = level;
            this.price = price;
            this.days = days;
        }

        public String getLevel() { return level; }
        public void setLevel(String level) { this.level = level; }
        public double getPrice() { return price; }
        public void setPrice(double price) { this.price = price; }
        public int getDays() { return days; }
        public void setDays(int days) { this.days = days; }
    }
}