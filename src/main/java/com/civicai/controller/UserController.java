
package com.civicai.controller;

import com.civicai.entity.User;
import com.civicai.service.UserService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // CITIZEN REGISTRATION
    @PostMapping("/register")
    public ResponseEntity<String> register(
            @RequestBody User user) {

        String result = userService.registerUser(user);

        if (result.equals("Email already registered")) {
            return ResponseEntity.badRequest().body(result);
        }

        return ResponseEntity.ok(result);
    }

    // USER LOGIN
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(
            @RequestBody LoginRequest request) {

        Map<String, String> result = userService.loginUser(
                request.getEmail(),
                request.getPassword()
        );

        if (result == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Invalid email or password")
            );
        }

        return ResponseEntity.ok(result);
    }

    // CREATE OFFICER ACCOUNT
    @PostMapping("/admin/create-officer")
    public ResponseEntity<Map<String, String>> createOfficer(
            @RequestBody OfficerCreateRequest request) {

        String result = userService.createOfficer(
                request.getName(),
                request.getEmail(),
                request.getPassword(),
                request.getPhone(),
                request.getDepartment()
        );

        if (!result.equals("Officer account created successfully")) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", result)
            );
        }

        return ResponseEntity.ok(
                Map.of("message", result)
        );
    }

    // OFFICER CREATION REQUEST
    public static class OfficerCreateRequest {

        private String name;
        private String email;
        private String password;
        private String phone;
        private String department;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getDepartment() {
            return department;
        }

        public void setDepartment(String department) {
            this.department = department;
        }
    }

    // LOGIN REQUEST
    public static class LoginRequest {

        private String email;
        private String password;

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }
}
