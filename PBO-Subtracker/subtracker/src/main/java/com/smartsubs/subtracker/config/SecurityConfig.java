package com.smartsubs.subtracker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Izinkan akses ke halaman pendaftaran, login, aset statis, dan endpoint OAuth2 Google tanpa login
                .requestMatchers("/register", "/login", "/css/**", "/js/**", "/uploads/**", "/login/oauth2/**", "/images/**").permitAll()
                // Batasi halaman admin agar hanya bisa diakses oleh user dengan Role ADMIN
                .requestMatchers("/admin/**").hasRole("ADMIN")
                // Sisa request lainnya wajib login terlebih dahulu
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/home", true)
                .permitAll()
            )
            // INTEGRASI BARU: Menangani otentikasi menggunakan akun Google (OAuth2)
            .oauth2Login(oauth2 -> oauth2
                .loginPage("/login")
                .defaultSuccessUrl("/home", true)
            )
            .logout(logout -> logout
                // Menggunakan AntPathRequestMatcher memaksa Spring mengenali URL logout dengan tepat
                .logoutRequestMatcher(new AntPathRequestMatcher("/logout"))
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true) // Hapus session di server
                .clearAuthentication(true)    // Hapus data login user yang tersimpan
                .deleteCookies("JSESSIONID") // Bersihkan cookies browser agar tidak mentah
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.sendRedirect("/home");
                })
            );

        return http.build();
    }
}