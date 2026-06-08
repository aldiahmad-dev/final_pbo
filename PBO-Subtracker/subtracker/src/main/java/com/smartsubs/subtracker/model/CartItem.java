package com.smartsubs.subtracker.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "cart_items")
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Primary key di database (berbeda dari product_id)

    @Column(name = "product_id")
    private Long product_id;

    @Column(name = "subscription_id")
    private Long subscription_id;

    @Column(name = "provider_name")
    private String provider_name;

    @Column(name = "name")
    private String name;

    @Column(name = "image_url", length = 1000)
    private String image_url;

    @Column(name = "level")
    private String level;

    @Column(name = "duration")
    private Integer duration;

    @Column(name = "price")
    private Double price;

    // Tipe item: "PRODUCT" atau "BUNDLE"
    @Column(name = "item_type")
    private String itemType = "PRODUCT";

    // Relasi ke User pemilik keranjang
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // --- CONSTRUCTOR ---
    public CartItem() {}

    // Constructor khusus untuk membungkus promo bundling di halaman Beranda
    public CartItem(String name, Double price, String image_url) {
        this.name = name;
        this.provider_name = name;
        this.price = price;
        this.image_url = image_url;
        this.level = "Bundle";
        this.duration = 30;
        this.itemType = "BUNDLE";
    }

    // --- GETTER & SETTER ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProduct_id() { return product_id; }
    public void setProduct_id(Long product_id) { this.product_id = product_id; }

    public Long getSubscription_id() { return subscription_id; }
    public void setSubscription_id(Long subscription_id) { this.subscription_id = subscription_id; }

    public String getProvider_name() {
        return (provider_name != null && !provider_name.isBlank()) ? provider_name : name;
    }
    public void setProvider_name(String provider_name) { this.provider_name = provider_name; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getImage_url() { return image_url; }
    public void setImage_url(String image_url) { this.image_url = image_url; }

    // Alias getter agar Thymeleaf bisa membaca ${product.imageUrl}
    public String getImageUrl() { return image_url; }

    // Alias getter agar Thymeleaf bisa membaca ${product.providerName}
    public String getProviderName() {
        return (provider_name != null && !provider_name.isBlank()) ? provider_name : name;
    }

    // Alias getter agar Thymeleaf bisa membaca ${product.productId}
    public Long getProductId() { return product_id; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public Integer getDuration() { return duration; }
    public void setDuration(Integer duration) { this.duration = duration; }

    public Double getPrice() { return price; }
    public void setPrice(Double price) { this.price = price; }

    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}