
package com.project.library.controller;

import com.project.library.dto.UserRequest;
import com.project.library.dto.UserResponse;
import com.project.library.entity.User;
import com.project.library.repository.LoanRepository;
import com.project.library.repository.UserRepository;
import com.project.library.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final LoanRepository loanRepository;

    public UserController(
            UserService userService,
            UserRepository userRepository,
            LoanRepository loanRepository) {

        this.userService = userService;
        this.userRepository = userRepository;
        this.loanRepository = loanRepository;
    }

    @GetMapping
    public List<UserResponse> findAll() {

        return userService.findAll()
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public UserResponse findById(
            @PathVariable("id") Long id) {

        return UserResponse.from(getUser(id));
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(
            @Valid @RequestBody UserRequest request) {

        String email = normalizeEmail(request.email());

        checkEmail(email, null);

        User user = new User(
                email,
                "NOT_CONFIGURED",
                request.firstName(),
                request.lastName());

        UserResponse response =
                UserResponse.from(userService.save(user));

        return ResponseEntity
                .created(URI.create("/api/users/" + response.id()))
                .body(response);
    }

    @PutMapping("/{id}")
    public UserResponse update(
            @PathVariable("id") Long id,
            @Valid @RequestBody UserRequest request) {

        User user = getUser(id);

        String email = normalizeEmail(request.email());

        checkEmail(email, id);

        user.setEmail(email);
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());

        return UserResponse.from(userService.save(user));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable("id") Long id) {

        getUser(id);

        if (!loanRepository.findByUserId(id).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User has loan records");
        }

        userService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/email/{email}")
    public UserResponse findByEmail(
            @PathVariable("email") String email) {

        return userService.findByEmail(normalizeEmail(email))
                .map(UserResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));
    }

    @GetMapping("/search")
    public List<UserResponse> search(
            @RequestParam("name") String name) {

        return userRepository
                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
                        name, name)
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @GetMapping("/active-loans")
    public List<UserResponse> findUsersWithActiveLoans() {

        return userRepository.findUsersWithActiveLoans()
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    private User getUser(Long id) {

        return userService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));
    }

    private void checkEmail(String email, Long currentId) {

        userService.findByEmail(email).ifPresent(existing -> {

            if (!existing.getId().equals(currentId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Email already exists");
            }
        });
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
