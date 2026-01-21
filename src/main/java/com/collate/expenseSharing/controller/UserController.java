package com.collate.expenseSharing.controller;

import com.collate.expenseSharing.dto.ApiResponse;
import com.collate.expenseSharing.entity.User;
import com.collate.expenseSharing.repo.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("v1/api/users")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PostMapping("/create")
    public ResponseEntity<ApiResponse<User>> createUser(@RequestBody User user) {
        User savedUser = userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.success("User created successfully", savedUser));
    }
}
