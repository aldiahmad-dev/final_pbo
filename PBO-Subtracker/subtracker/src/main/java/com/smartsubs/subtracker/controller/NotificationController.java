package com.smartsubs.subtracker.controller;

import com.smartsubs.subtracker.model.User;
import com.smartsubs.subtracker.repository.NotificationRepository;
import com.smartsubs.subtracker.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepo;
    private final UserRepository userRepo;

    public NotificationController(NotificationRepository notificationRepo, UserRepository userRepo) {
        this.notificationRepo = notificationRepo;
        this.userRepo = userRepo;
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        return userRepo.findByUsername(auth.getName());
    }

    // Tandai semua notifikasi sebagai sudah dibaca, lalu redirect ke home
    @PostMapping("/mark-all-read")
    @Transactional
    public String markAllRead() {
        User user = getCurrentUser();
        if (user != null) {
            notificationRepo.markAllAsRead(user);
        }
        return "redirect:/home";
    }
}