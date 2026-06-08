package com.smartsubs.subtracker.controller;

import com.smartsubs.subtracker.model.Subscription;
import com.smartsubs.subtracker.model.User;
import com.smartsubs.subtracker.model.ServiceCatalog;
import com.smartsubs.subtracker.model.ServiceCatalog.Plan;
import com.smartsubs.subtracker.model.SharingRoom;
import com.smartsubs.subtracker.model.SharingMember;
import com.smartsubs.subtracker.repository.SubscriptionRepository;
import com.smartsubs.subtracker.repository.UserRepository;
import com.smartsubs.subtracker.repository.ServiceCatalogRepository;
import com.smartsubs.subtracker.repository.SharingRoomRepository;
import com.smartsubs.subtracker.repository.SharingMemberRepository;
import com.smartsubs.subtracker.repository.CartItemRepository;
import com.smartsubs.subtracker.repository.NotificationRepository;
import com.smartsubs.subtracker.model.Notification;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class MainController {

    private final UserRepository userRepo;
    private final SubscriptionRepository subRepo;
    private final ServiceCatalogRepository catalogRepo;
    private final SharingRoomRepository sharingRoomRepo;
    private final SharingMemberRepository sharingMemberRepo; 
    private final PasswordEncoder passwordEncoder;
    private final CartItemRepository cartItemRepo;
    private final NotificationRepository notificationRepo;

    public MainController(UserRepository userRepo, SubscriptionRepository subRepo, 
                          ServiceCatalogRepository catalogRepo, SharingRoomRepository sharingRoomRepo, 
                          SharingMemberRepository sharingMemberRepo, PasswordEncoder passwordEncoder,
                          CartItemRepository cartItemRepo,
                          NotificationRepository notificationRepo) {
        this.userRepo = userRepo;
        this.subRepo = subRepo;
        this.catalogRepo = catalogRepo;
        this.sharingRoomRepo = sharingRoomRepo;
        this.sharingMemberRepo = sharingMemberRepo;
        this.passwordEncoder = passwordEncoder;
        this.cartItemRepo = cartItemRepo;
        this.notificationRepo = notificationRepo;
    }

    @PostConstruct
    @Transactional
    public void initDefaultCatalog() {
        if (catalogRepo.count() == 0) {
            List<ServiceCatalog> defaultApps = new ArrayList<>();
            defaultApps.add(new ServiceCatalog("YouTube Premium", "https://upload.wikimedia.org/wikipedia/commons/e/ef/Youtube_logo.png", List.of(
                new Plan("Weekly", 15000.0, 7), new Plan("Monthly", 59000.0, 30), new Plan("Yearly", 550000.0, 365)
            )));
            defaultApps.add(new ServiceCatalog("Spotify Premium", "https://upload.wikimedia.org/wikipedia/commons/1/19/Spotify_logo_without_text.svg", List.of(
                new Plan("Weekly", 12000.0, 7), new Plan("Monthly", 54990.0, 30), new Plan("Yearly", 499000.0, 365)
            )));
            defaultApps.add(new ServiceCatalog("Netflix Premium", "https://upload.wikimedia.org/wikipedia/commons/0/08/Netflix_2015_logo.svg", List.of(
                new Plan("Weekly", 45000.0, 7), new Plan("Monthly", 186000.0, 30), new Plan("Yearly", 1700000.0, 365)
            )));
            defaultApps.add(new ServiceCatalog("Disney+ Hotstar", "https://upload.wikimedia.org/wikipedia/commons/3/3e/Disney%2B_logo.svg", List.of(
                new Plan("Weekly", 10000.0, 7), new Plan("Monthly", 39000.0, 30), new Plan("Yearly", 350000.0, 365)
            )));
            defaultApps.add(new ServiceCatalog("Discord Nitro", "https://upload.wikimedia.org/wikipedia/commons/7/73/Discord_Color_Custom_Logo.svg", List.of(
                new Plan("Weekly", 20000.0, 7), new Plan("Monthly", 83149.0, 30), new Plan("Yearly", 831900.0, 365)
            )));
            defaultApps.add(new ServiceCatalog("Adobe Creative Cloud", "https://upload.wikimedia.org/wikipedia/commons/4/4c/Adobe_Creative_Cloud_rainbow_icon.svg", List.of(
                new Plan("Weekly", 50000.0, 7), new Plan("Monthly", 190000.0, 30), new Plan("Yearly", 2000000.0, 365)
            )));
            catalogRepo.saveAll(defaultApps);
        }
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) return null;
        return userRepo.findByUsername(auth.getName());
    }

    @GetMapping("/")
    public String rootRedirect() {
        return "redirect:/home";
    }

    @GetMapping("/home")
    public String homePage(Model model, HttpSession session, @RequestParam(required = false) String error) {
        User user = getCurrentUser();
        if (user == null) return "redirect:/login";

        model.addAttribute("username", user.getUsername());
        model.addAttribute("userRole", user.getRole());
        model.addAttribute("userId", user.getId()); 

        if (error != null) {
            model.addAttribute("errorMessage", "Grup sharing untuk langganan ini sudah ada");
        }

        if ("ROLE_ADMIN".equals(user.getRole())) {
            setupAdminDashboard(model);
            return "admin-dashboard";
        }

        setupUserDashboard(user, model, session);
        return "home";
    }

    @GetMapping("/my-subscriptions")
    public String mySubscriptions(Model model) {
        User user = getCurrentUser();
        if (user == null) return "redirect:/login";

        List<Subscription> subs = subRepo.findByUser(user);
        model.addAttribute("subscriptions", subs);
        model.addAttribute("userRole", user.getRole());
        model.addAttribute("products", catalogRepo.findAll());

        return "my-subscriptions";
    }

    @GetMapping("/subscription/payment-process")
    public String showPayment(@RequestParam String name, 
                              @RequestParam double price, 
                              @RequestParam String imageUrl, 
                              @RequestParam(defaultValue = "30") int duration,
                              @RequestParam(defaultValue = "Monthly") String level,
                              Model model) {
        model.addAttribute("name", name);
        model.addAttribute("price", price);
        model.addAttribute("imageUrl", imageUrl);
        model.addAttribute("duration", duration);
        model.addAttribute("level", level);
        return "payment-page";
    }

    @PostMapping("/subscription/purchase")
    @Transactional
    public String purchaseSubscription(@RequestParam String name, 
                                       @RequestParam double price, 
                                       @RequestParam String imageUrl,
                                       @RequestParam(defaultValue = "30") int duration,
                                       @RequestParam(defaultValue = "Monthly") String level,
                                       RedirectAttributes redirectAttributes) {
        User user = getCurrentUser();
        if (user == null) return "redirect:/login";

        Subscription newSub = new Subscription();
        newSub.setProviderName(name + " (" + level + ")"); 
        newSub.setPrice(price);
        newSub.setImageUrl(imageUrl);
        newSub.setRenewalDate(LocalDate.now().plusDays(duration));
        newSub.setUser(user);

        subRepo.save(newSub);
        redirectAttributes.addFlashAttribute("success", "Berhasil membeli langganan baru!");
        return "redirect:/home";
    }

    @PostMapping("/subscription/confirm")
    @Transactional
    public String confirmSubscription(@RequestParam("name") String name,
                                      @RequestParam("price") double price,
                                      @RequestParam(value = "imageUrl", required = false, defaultValue = "https://upload.wikimedia.org/wikipedia/commons/e/ef/Youtube_logo.png") String imageUrl,
                                      @RequestParam(defaultValue = "30") int duration,
                                      @RequestParam(defaultValue = "Monthly") String level,
                                      RedirectAttributes redirectAttributes) {
        User user = getCurrentUser();
        if (user == null) return "redirect:/login";

        Subscription newSub = new Subscription();
        String formattedName = name + " (" + level + ")";
        newSub.setProviderName(formattedName); 
        newSub.setPrice(price);
        newSub.setImageUrl(imageUrl);
        newSub.setRenewalDate(LocalDate.now().plusDays(duration));
        newSub.setUser(user);

        subRepo.save(newSub);

        redirectAttributes.addFlashAttribute("showReceipt", true);
        redirectAttributes.addFlashAttribute("receiptProvider", formattedName);
        redirectAttributes.addFlashAttribute("receiptPrice", price);
        redirectAttributes.addFlashAttribute("receiptDate", LocalDate.now().toString());
        redirectAttributes.addFlashAttribute("success", "Berhasil mengonfirmasi dan menambahkan langganan baru!");
        return "redirect:/home";
    }

    @GetMapping("/subscription/cancel/{id}")
    @Transactional
    public String cancelSubscription(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        if (id != null) {
            Subscription sub = subRepo.findById(id).orElse(null);
            if (sub != null) {
                sharingRoomRepo.findBySubscription(sub).ifPresent(sharingRoomRepo::delete);
                subRepo.delete(sub);
                redirectAttributes.addFlashAttribute("successMessage", "Langganan berhasil dibatalkan.");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Data langganan tidak ditemukan.");
            }
        }
        return "redirect:/home";
    }

    public static class BundleItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private String name;
        private Double price;

        public BundleItem(String name, Double price) {
            this.name = name;
            this.price = price;
        }
        public String getName() { return name; }
        public Double getPrice() { return price; }
    }

    @PostMapping("/admin/aplikasi/add")
    @Transactional
    public String addAplikasiBaru(@RequestParam String appName, 
                                  @RequestParam String imageUrl,
                                  @RequestParam double monthlyPrice,
                                  @RequestParam double yearlyPrice,
                                  RedirectAttributes redirectAttributes) {
        List<Plan> customPlans = List.of(
            new Plan("Weekly", Math.round(monthlyPrice / 4.0), 7),
            new Plan("Monthly", monthlyPrice, 30),
            new Plan("Yearly", yearlyPrice, 365)
        );
        catalogRepo.save(new ServiceCatalog(appName, imageUrl, customPlans));
        redirectAttributes.addFlashAttribute("successMessage", "Aplikasi baru berhasil ditambahkan ke katalog.");
        return "redirect:/my-subscriptions";
    }

    @GetMapping("/admin/aplikasi/delete/{name}")
    @Transactional 
    public String deleteAplikasi(@PathVariable String name, RedirectAttributes redirectAttributes) {
        catalogRepo.deleteByNameIgnoreCase(name);
        redirectAttributes.addFlashAttribute("successMessage", "Aplikasi berhasil dihapus dari katalog.");
        return "redirect:/my-subscriptions";
    }

    @GetMapping("/admin/user/delete/{id}")
    @Transactional
    public String deleteUserAtauAdmin(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        if (id == null) return "redirect:/home";
        User targetUser = userRepo.findById(id).orElse(null);
        if (targetUser != null) {
            List<Subscription> userSubs = subRepo.findByUser(targetUser);
            for (Subscription sub : userSubs) {
                sharingRoomRepo.findBySubscription(sub).ifPresent(sharingRoomRepo::delete);
            }
            subRepo.deleteByUser(targetUser);
            userRepo.delete(targetUser);
            redirectAttributes.addFlashAttribute("successMessage", "Pengguna berhasil dihapus.");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Pengguna tidak ditemukan.");
        }
        return "redirect:/home";
    }

    @PostMapping("/admin/add")
    @Transactional
    public String addAdmin(@RequestParam String username, @RequestParam String password, RedirectAttributes redirectAttributes) {
        if (userRepo.findByUsername(username) != null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Username sudah digunakan!");
            return "redirect:/home";
        }
        User newAdmin = new User();
        newAdmin.setUsername(username);
        newAdmin.setPassword(passwordEncoder.encode(password)); 
        newAdmin.setRole("ROLE_ADMIN");
        newAdmin.setEnabled(true);
        userRepo.save(newAdmin);
        redirectAttributes.addFlashAttribute("successMessage", "Admin baru berhasil didaftarkan.");
        return "redirect:/home";
    }

    @GetMapping("/admin/user/ban/{id}")
    @Transactional
    public String banUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        User targetUser = userRepo.findById(id).orElse(null);
        if (targetUser != null) {
            targetUser.setEnabled(!targetUser.isEnabled());
            userRepo.save(targetUser);
        }
        return "redirect:/home";
    }

    private void setupAdminDashboard(Model model) {
        List<User> allUsers = userRepo.findAll();
        List<Subscription> allSubs = subRepo.findAll();

        model.addAttribute("totalUsers", userRepo.count());
        model.addAttribute("totalData", subRepo.count());

        double totalRevenue = allSubs.stream()
                .mapToDouble(s -> s.getPrice() != null ? s.getPrice() : 0.0)
                .sum();
        model.addAttribute("totalRevenue", totalRevenue);

        List<User> admins = allUsers.stream()
                .filter(u -> "ROLE_ADMIN".equals(u.getRole()))
                .collect(Collectors.toList());
        model.addAttribute("admins", admins);

        List<User> members = allUsers.stream()
                .filter(u -> !"ROLE_ADMIN".equals(u.getRole()))
                .collect(Collectors.toList());
        model.addAttribute("users", members);

        List<Subscription> recentTransactions = allSubs.stream()
                .sorted(Comparator.comparing(Subscription::getId).reversed())
                .limit(5)
                .collect(Collectors.toList());
        model.addAttribute("recentTransactions", recentTransactions);
        model.addAttribute("adminChartLabels", List.of("Jan", "Feb", "Mar", "Apr", "Mei"));
        model.addAttribute("adminChartData", List.of(1, 3, 2, 4, allUsers.size()));
    }

    @SuppressWarnings("unchecked")
    private void setupUserDashboard(User user, Model model, HttpSession session) {
        // Langganan milik sendiri
        List<Subscription> ownSubs = subRepo.findByUser(user);

        // ✅ Langganan dari sharing room yang sudah ACCEPTED
        List<SharingMember> acceptedMemberships = sharingMemberRepo.findByRoomOwnerAndStatus(user, "ACCEPTED");
        // Ambil juga membership di room yang BUKAN milik user (sebagai anggota biasa)
        List<SharingMember> allAccepted = sharingMemberRepo.findAll().stream()
            .filter(m -> m.getUser().getId().equals(user.getId()) && "ACCEPTED".equals(m.getStatus()))
            .collect(Collectors.toList());

        // Buat virtual Subscription dari setiap membership yang disetujui
        List<Subscription> sharingSubscriptions = allAccepted.stream()
            .filter(m -> !m.getSharingRoom().getSubscription().getUser().getId().equals(user.getId()))
            .map(m -> {
                Subscription s = new Subscription();
                Subscription original = m.getSharingRoom().getSubscription();
                s.setProviderName(original.getProviderName().split("\\(")[0].trim() + " (Patungan)");
                s.setPrice(m.getSplitPrice());
                s.setImageUrl(original.getImageUrl());
                s.setRenewalDate(original.getRenewalDate());
                s.setUser(user);
                return s;
            })
            .collect(Collectors.toList());

        // Gabungkan langganan sendiri + langganan patungan
        List<Subscription> allSubs = new ArrayList<>();
        allSubs.addAll(ownSubs);
        allSubs.addAll(sharingSubscriptions);

        double totalSpending = allSubs.stream()
                .mapToDouble(s -> s.getPrice() != null ? s.getPrice() : 0.0)
                .sum();

        double budgetLimit = user.getBudgetLimit() != null ? user.getBudgetLimit() : 1000000.0;
        double usagePercentage = (totalSpending / budgetLimit) * 100;
        double displayPercentage = Math.min(usagePercentage, 100.0);

        List<Subscription> sortedSubs = allSubs.stream()
                .sorted(Comparator.comparing(Subscription::getRenewalDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());

        List<SharingRoom> allRooms = sharingRoomRepo.findAll();
        List<SharingRoom> activeRooms = allRooms.stream()
                .filter(room -> "ACTIVE".equalsIgnoreCase(room.getStatus()))
                .collect(Collectors.toList());

        List<SharingMember> pendingRequests = sharingMemberRepo.findByRoomOwnerAndStatus(user, "PENDING"); 

        model.addAttribute("pendingRequests", pendingRequests);
        model.addAttribute("incomingRequests", pendingRequests);
        model.addAttribute("daftarLapak", activeRooms);
        model.addAttribute("sharingRooms", activeRooms);
        model.addAttribute("activeRooms", activeRooms);
        model.addAttribute("subscriptions", sortedSubs);
        model.addAttribute("totalSubs", allSubs.size());
        model.addAttribute("totalSpending", totalSpending);
        model.addAttribute("jumlahLayanan", allSubs.size());
        model.addAttribute("budgetLimit", budgetLimit);
        model.addAttribute("usagePercentage", displayPercentage);
        model.addAttribute("isLimitExceeded", usagePercentage >= 80);
        model.addAttribute("chartLabels", List.of("Jan", "Feb", "Mar", "Apr", "Mei"));
        model.addAttribute("chartData", List.of(150000.0, 180000.0, 200000.0, 250000.0, totalSpending));

        // Keranjang
        int count = cartItemRepo.findByUser(user).size();
        session.setAttribute("cartCount", count);
        model.addAttribute("cartCount", count);

        // Notifikasi
        java.util.List<Notification> notifications = notificationRepo.findByUserOrderByCreatedAtDesc(user);
        long unreadCount = notificationRepo.countByUserAndReadFalse(user);
        model.addAttribute("notifications", notifications);
        model.addAttribute("unreadCount", unreadCount);
    }
}