
package com.civicai.service;

import com.civicai.entity.User;
import com.civicai.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Map;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final ExcelExportService excelExportService;
    private final JwtService jwtService;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public UserService(UserRepository userRepository,
                       ExcelExportService excelExportService,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.excelExportService = excelExportService;
        this.jwtService = jwtService;
    }

    // CITIZEN REGISTRATION
    public String registerUser(User user) {

        if (userRepository.existsByEmail(user.getEmail())) {
            return "Email already registered";
        }

        user.setRole("CITIZEN");
        user.setDepartment(null);

        user.setPassword(
                passwordEncoder.encode(user.getPassword())
        );

        userRepository.save(user);

        excelExportService.exportUser(
                user.getName(),
                user.getEmail(),
                user.getPhone()
        );

        return "Registration successful";
    }

    // USER LOGIN
    public Map<String, String> loginUser(
            String email, String password) {

        User user = userRepository.findByEmail(email)
                .orElse(null);

        if (user == null ||
                !passwordEncoder.matches(
                        password, user.getPassword())) {
            return null;
        }

        String token = jwtService.generateToken(email);

        return Map.of(
                "message", "Login successful",
                "token", token,
                "role", user.getRole()
        );
    }

    // CREATE OFFICER ACCOUNT
    public String createOfficer(
            String name,
            String email,
            String password,
            String phone,
            String department) {

        if (userRepository.existsByEmail(email)) {
            return "Email already registered";
        }

        if (name == null || name.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()
                || department == null || department.isBlank()) {
            return "Required officer details are missing";
        }

        User officer = new User();

        officer.setName(name);
        officer.setEmail(email);
        officer.setPassword(
                passwordEncoder.encode(password)
        );
        officer.setPhone(phone);
        officer.setRole("OFFICER");
        officer.setDepartment(department);

        userRepository.save(officer);

        excelExportService.exportUser(
                officer.getName(),
                officer.getEmail(),
                officer.getPhone()
        );

        return "Officer account created successfully";
    }
}
