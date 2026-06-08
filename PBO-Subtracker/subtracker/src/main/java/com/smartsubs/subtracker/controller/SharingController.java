package com.smartsubs.subtracker.controller;

import com.smartsubs.subtracker.model.*;
import com.smartsubs.subtracker.repository.NotificationRepository;
import com.smartsubs.subtracker.repository.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/api/sharing")
public class SharingController {

    private final SubscriptionRepository subscriptionRepository;
    private final SharingRoomRepository sharingRoomRepository;
    private final SharingMemberRepository sharingMemberRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;

    // Menggunakan Constructor Injection (Best Practice)
    public SharingController(SubscriptionRepository subscriptionRepository,
                             SharingRoomRepository sharingRoomRepository,
                             SharingMemberRepository sharingMemberRepository,
                             UserRepository userRepository,
                             NotificationRepository notificationRepository) {
        this.subscriptionRepository = subscriptionRepository;
        this.sharingRoomRepository = sharingRoomRepository;
        this.sharingMemberRepository = sharingMemberRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
    }

    /**
     * Helper untuk mengambil data User yang sedang login secara aman dari Security Context
     */
    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return null;
        }
        return userRepository.findByUsername(auth.getName());
    }

    /**
     * 1. MEMBUAT GRUP SHARING (Buka Patungan)
     */
    @PostMapping("/room/create")
    @Transactional
    public String createSharingRoom(@RequestParam("subscriptionId") Long subscriptionId, 
                                    @RequestParam("maxSlots") Integer maxSlots,
                                    RedirectAttributes redirectAttributes) {
        
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return "redirect:/login";
        }

        Optional<Subscription> subscriptionOpt = subscriptionRepository.findById(subscriptionId);
        if (subscriptionOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Data langganan tidak ditemukan.");
            return "redirect:/home";
        }

        Subscription subscription = subscriptionOpt.get();
        
        // Cek kepemilikan: Hanya pemilik subscription yang boleh membuka grup sharing
        if (!subscription.getUser().getId().equals(currentUser.getId())) {
            redirectAttributes.addFlashAttribute("error", "Anda tidak memiliki akses untuk membuka grup dari langganan ini.");
            return "redirect:/home";
        }

        // Cek apakah langganan ini sudah pernah dibuat grup sharing sebelumnya
        if (sharingRoomRepository.findBySubscription(subscription).isPresent()) {
            redirectAttributes.addFlashAttribute("error", "Grup sharing untuk langganan ini sudah ada.");
            return "redirect:/home";
        }

        // Inisialisasi Objek Room
        SharingRoom room = new SharingRoom();
        room.setSubscription(subscription);
        room.setMaxSlots(maxSlots);
        room.setStatus("ACTIVE");

        // Perhitungan harga patungan untuk Owner/Host grup (Total Harga / Max Slot)
        Double originalPrice = subscription.getPrice();
        Double splitPrice = (originalPrice != null ? originalPrice : 0.0) / maxSlots;

        // FIX FIX_CRASH: Daftarkan pembuat kamar ke tabel relasi members melalui SharingMember
        SharingMember owner = new SharingMember();
        owner.setSharingRoom(room);
        owner.setUser(currentUser);
        owner.setSplitPrice(splitPrice);
        owner.setStatus("ACCEPTED"); // Otomatis disetujui karena dia adalah Owner grup

        // Bungkus owner ke dalam list members milik SharingRoom
        List<SharingMember> memberList = new ArrayList<>();
        memberList.add(owner);
        room.setMembers(memberList);

        // Simpan ke database (CascadeType.ALL akan otomatis menyimpan data owner di tabel members)
        sharingRoomRepository.save(room);
        
        redirectAttributes.addFlashAttribute("success", "Grup sharing berhasil dibuka dengan " + maxSlots + " slot.");
        return "redirect:/home"; 
    }

    /**
     * 2. GABUNG KE GRUP SHARING (Join Request)
     */
    @PostMapping("/room/{roomId}/join")
    @Transactional
    public String requestToJoinRoom(@PathVariable("roomId") Long roomId, 
                                    RedirectAttributes redirectAttributes) {
        
        User user = getCurrentUser();
        if (user == null) {
            return "redirect:/login";
        }

        Optional<SharingRoom> roomOpt = sharingRoomRepository.findById(roomId);
        if (roomOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Grup patungan tidak ditemukan.");
            return "redirect:/home";
        }

        SharingRoom room = roomOpt.get();

        // Validasi jika room sudah penuh atau tidak aktif sebelum memproses join
        if ("FULL".equalsIgnoreCase(room.getStatus()) || !"ACTIVE".equalsIgnoreCase(room.getStatus())) {
            redirectAttributes.addFlashAttribute("error", "Grup patungan sudah penuh atau sudah tidak aktif.");
            return "redirect:/home";
        }

        // Validasi jika pemilik langganan mencoba join ke grupnya sendiri
        if (room.getSubscription().getUser().getId().equals(user.getId())) {
            redirectAttributes.addFlashAttribute("error", "Anda adalah pemilik langganan ini.");
            return "redirect:/home";
        }

        // Cek apakah user sudah terdaftar di grup ini (PENDING/ACCEPTED)
        if (sharingMemberRepository.findBySharingRoomAndUser(room, user).isPresent()) {
            redirectAttributes.addFlashAttribute("error", "Anda sudah mengirim permintaan atau bergabung di grup ini.");
            return "redirect:/home";
        }

        // Hitung pembagian harga otomatis (Total Harga / Max Slot)
        Double originalPrice = room.getSubscription().getPrice();
        Double splitPrice = (originalPrice != null ? originalPrice : 0.0) / room.getMaxSlots();

        SharingMember member = new SharingMember();
        member.setSharingRoom(room);
        member.setUser(user);
        member.setSplitPrice(splitPrice);
        member.setStatus("PENDING"); 

        sharingMemberRepository.save(member);
        
        redirectAttributes.addFlashAttribute("success", "Permintaan bergabung berhasil dikirim. Menunggu persetujuan pemilik.");
        return "redirect:/home";
    }

    /**
     * 3. PERSETUJUAN ANGGOTA (Approve/Reject Member)
     */
    @PostMapping("/member/{memberId}/respond")
    @Transactional
    public String respondToMember(@PathVariable("memberId") Long memberId, 
                                  @RequestParam("action") String action,
                                  RedirectAttributes redirectAttributes) {
        
        User currentUser = getCurrentUser();
        if (currentUser == null) {
            return "redirect:/login";
        }

        Optional<SharingMember> memberOpt = sharingMemberRepository.findById(memberId);
        if (memberOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Permintaan anggota tidak ditemukan.");
            return "redirect:/home";
        }

        SharingMember member = memberOpt.get();
        SharingRoom room = member.getSharingRoom();

        // [PROTEKSI KEAMANAN] Validasi apakah user yang merespon benar-benar owner dari room
        if (!room.getSubscription().getUser().getId().equals(currentUser.getId())) {
            redirectAttributes.addFlashAttribute("error", "Anda tidak memiliki hak akses untuk mengelola grup ini.");
            return "redirect:/home";
        }

        // Menggunakan optimalisasi repository: Hitung jumlah member yang saat ini sudah 'ACCEPTED'
        long acceptedCount = sharingMemberRepository.countBySharingRoomAndStatus(room, "ACCEPTED");

        if ("APPROVE".equalsIgnoreCase(action)) {
            // Validasi ketersediaan slot (Anggota maksimal = maxSlots - 1 karena 1 slot milik Owner)
            if (acceptedCount >= room.getMaxSlots()) {
                room.setStatus("FULL");
                sharingRoomRepository.save(room);
                redirectAttributes.addFlashAttribute("error", "Grup sudah penuh, tidak bisa menerima anggota lagi.");
                return "redirect:/home";
            }

            member.setStatus("ACCEPTED");
            sharingMemberRepository.save(member);

            // Kirim notifikasi ke user yang disetujui
            String roomName = room.getSubscription().getProviderName().split("\\(")[0].trim();
            Notification notif = new Notification(
                member.getUser(),
                "Permintaan Patungan Disetujui! 🎉",
                "Selamat! Kamu telah resmi bergabung ke grup patungan " + roomName + ". Harga patunganmu: Rp " + String.format("%,.0f", member.getSplitPrice()) + "/bulan."
            );
            notificationRepository.save(notif);
            
            // Jika setelah disetujui slot langsung penuh, update status room menjadi FULL
            if ((acceptedCount + 1) >= room.getMaxSlots()) {
                room.setStatus("FULL");
                sharingRoomRepository.save(room);
            }

            redirectAttributes.addFlashAttribute("success", "Anggota berhasil disetujui bergabung.");
            return "redirect:/home";
            
        } else if ("REJECT".equalsIgnoreCase(action)) {
            member.setStatus("REJECTED");
            sharingMemberRepository.save(member);

            // Kirim notifikasi ke user yang ditolak
            String rejectedRoomName = room.getSubscription().getProviderName().split("\\(")[0].trim();
            Notification rejectNotif = new Notification(
                member.getUser(),
                "Permintaan Patungan Ditolak",
                "Permintaanmu untuk bergabung ke grup patungan " + rejectedRoomName + " tidak disetujui oleh pemilik."
            );
            notificationRepository.save(rejectNotif);

            redirectAttributes.addFlashAttribute("success", "Permintaan anggota ditolak.");
            return "redirect:/home";
        }

        redirectAttributes.addFlashAttribute("error", "Aksi tidak valid (Gunakan 'APPROVE' atau 'REJECT').");
        return "redirect:/home";
    }
}