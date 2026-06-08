package com.smartsubs.subtracker.controller;

import com.smartsubs.subtracker.model.CartItem;
import com.smartsubs.subtracker.model.User;
import com.smartsubs.subtracker.repository.CartItemRepository;
import com.smartsubs.subtracker.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/cart")
public class CartController {

    private final CartItemRepository cartItemRepo;
    private final UserRepository userRepo;

    public CartController(CartItemRepository cartItemRepo, UserRepository userRepo) {
        this.cartItemRepo = cartItemRepo;
        this.userRepo = userRepo;
    }

    // Helper: ambil user yang sedang login
    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) return null;
        return userRepo.findByUsername(auth.getName());
    }

    // 1. Menampilkan Halaman Keranjang — data diambil dari DATABASE
    @GetMapping
    public String showCart(HttpSession session, Model model) {
        User user = getCurrentUser();
        if (user == null) return "redirect:/login";

        List<CartItem> cartProducts = cartItemRepo.findByUserAndItemType(user, "PRODUCT");
        List<CartItem> cartBundles  = cartItemRepo.findByUserAndItemType(user, "BUNDLE");

        int cartCount = cartProducts.size() + cartBundles.size();
        double totalPrice = cartProducts.stream().mapToDouble(CartItem::getPrice).sum()
                          + cartBundles.stream().mapToDouble(CartItem::getPrice).sum();

        // Sinkronisasi session agar badge navbar tetap akurat
        session.setAttribute("cartCount", cartCount);

        model.addAttribute("cartProducts", cartProducts);
        model.addAttribute("cartBundles", cartBundles);
        model.addAttribute("cartCount", cartCount);
        model.addAttribute("totalPrice", totalPrice);
        model.addAttribute("hasBundle", !cartBundles.isEmpty());
        model.addAttribute("username", user.getUsername());

        return "cart";
    }

    // 2. Tambah Produk Satuan dari Katalog — disimpan ke DATABASE
    @PostMapping("/add")
    @ResponseBody
    @Transactional
    public ResponseEntity<?> addToCart(
            @RequestParam("productId") Long productId,
            @RequestParam("providerName") String providerName,
            @RequestParam("imageUrl") String imageUrl,
            @RequestParam("level") String level,
            @RequestParam("duration") Integer duration,
            @RequestParam("price") Double price,
            HttpSession session) {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(Map.of("success", false, "message", "Silakan login terlebih dahulu."));
            }

            CartItem item = new CartItem();
            item.setProduct_id(productId);
            item.setProvider_name(providerName);
            item.setName(providerName);
            item.setImage_url(imageUrl);
            item.setLevel(level);
            item.setDuration(duration);
            item.setPrice(price);
            item.setItemType("PRODUCT");
            item.setUser(user);

            cartItemRepo.save(item);

            // Hitung total untuk update badge navbar
            long totalItems = cartItemRepo.findByUser(user).size();
            session.setAttribute("cartCount", (int) totalItems);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Produk berhasil ditambahkan ke keranjang",
                "cartCount", totalItems
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Gagal memproses data: " + e.getMessage()
            ));
        }
    }

    // 3. Tambah Bundle Promo dari Beranda — disimpan ke DATABASE
    @PostMapping("/add-bundle")
    @Transactional
    public String addBundleToCart(@RequestParam("bundleName") String bundleName,
                                  @RequestParam("price") Double price,
                                  HttpSession session) {
        User user = getCurrentUser();
        if (user == null) return "redirect:/login";

        CartItem newBundle = new CartItem(
            bundleName,
            price,
            "https://upload.wikimedia.org/wikipedia/commons/4/4c/Adobe_Creative_Cloud_rainbow_icon.svg"
        );
        newBundle.setUser(user);
        cartItemRepo.save(newBundle);

        long totalItems = cartItemRepo.findByUser(user).size();
        session.setAttribute("cartCount", (int) totalItems);

        return "redirect:/home";
    }

    // 4. Hapus satu item dari keranjang berdasarkan id database
    @GetMapping("/remove/product/{id}")
    @Transactional
    public String removeProduct(@PathVariable("id") Long id, HttpSession session) {
        User user = getCurrentUser();
        if (user != null) {
            cartItemRepo.deleteByIdAndUser(id, user);
            long totalItems = cartItemRepo.findByUser(user).size();
            session.setAttribute("cartCount", (int) totalItems);
        }
        return "redirect:/cart";
    }

    // 5. Hapus satu bundle dari keranjang berdasarkan id database
    @GetMapping("/remove/bundle/{id}")
    @Transactional
    public String removeBundle(@PathVariable("id") Long id, HttpSession session) {
        User user = getCurrentUser();
        if (user != null) {
            cartItemRepo.deleteByIdAndUser(id, user);
            long totalItems = cartItemRepo.findByUser(user).size();
            session.setAttribute("cartCount", (int) totalItems);
        }
        return "redirect:/cart";
    }

    // 6. Kosongkan seluruh keranjang user
    @GetMapping("/clear")
    @Transactional
    public String clearCart(@RequestParam(value = "redirect", defaultValue = "/cart") String redirectUrl,
                            HttpSession session) {
        User user = getCurrentUser();
        if (user != null) {
            cartItemRepo.deleteByUser(user);
            session.setAttribute("cartCount", 0);
        }
        return "redirect:" + redirectUrl;
    }
}