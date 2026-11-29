package com.klu.controller;

import com.klu.entity.User;
import com.klu.repository.UserRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
//
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;

    public AdminController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, String>> dashboard() {
        return ResponseEntity.ok(
            Map.of(
                "message", "Welcome Admin!",
                "access", "ADMIN_ONLY"
            )
        );
    }

    @GetMapping("/farmers")
    public ResponseEntity<List<Map<String, Object>>> getAllFarmers() {

        List<Map<String, Object>> farmers = userRepository.findAll()
            .stream()
            .filter(user -> "FARMER".equalsIgnoreCase(user.getRole()))
            .map(user -> {
                Map<String, Object> farmer = new HashMap<>();

                farmer.put("id", user.getId());
                farmer.put("name", user.getName());
                farmer.put("phoneNumber", user.getPhoneNumber());
                farmer.put("createdAt", user.getCreatedAt());

                return farmer;
            })
            .toList();

        return ResponseEntity.ok(farmers);
    }
}
