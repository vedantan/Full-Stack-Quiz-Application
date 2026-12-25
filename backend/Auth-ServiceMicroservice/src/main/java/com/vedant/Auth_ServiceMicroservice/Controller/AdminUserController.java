package com.vedant.Auth_ServiceMicroservice.Controller;

import com.vedant.Auth_ServiceMicroservice.Dao.UserRepository;
import com.vedant.Auth_ServiceMicroservice.Entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Admin panel API. Everything under /api/auth/admin/** needs ROLE_ADMIN (SecurityConfig),
 * checked from the caller's own JWT by JwtAuthFilter.
 */
@RestController
@RequestMapping("/api/auth/admin/users")
public class AdminUserController {

    private static final String ADMIN = "ROLE_ADMIN";
    private static final String USER = "ROLE_USER";
    private static final Set<String> ROLES = Set.of(ADMIN, USER);
    private static final int MAX_PAGE_SIZE = 100;

    @Autowired
    private UserRepository userRepository;

    /** Users, paged, optionally filtered by part of the username. Never returns passwords. */
    @GetMapping
    public ResponseEntity<?> list(@RequestParam(defaultValue = "") String search,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            return error(HttpStatus.BAD_REQUEST, "page must be >= 0 and size between 1 and " + MAX_PAGE_SIZE);
        }
        Page<User> users = userRepository.findByUsernameContainingIgnoreCase(
                search.trim(), PageRequest.of(page, size, Sort.by("username")));

        List<Map<String, Object>> content = users.getContent().stream().map(AdminUserController::view).toList();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("content", content);
        body.put("page", users.getNumber());
        body.put("size", users.getSize());
        body.put("totalElements", users.getTotalElements());
        body.put("totalPages", users.getTotalPages());
        body.put("adminCount", userRepository.countByRole(ADMIN));
        return ResponseEntity.ok(body);
    }

    /**
     * Changes a user's role. Body: { "role": "ROLE_ADMIN" | "ROLE_USER" }.
     * An admin cannot change their own role, and the last admin cannot be demoted.
     * The new role applies from the user's next login (the role is inside their JWT).
     */
    @PutMapping("/{username}/role")
    @Transactional
    public ResponseEntity<?> changeRole(@PathVariable String username,
                                        @RequestBody Map<String, String> request,
                                        Authentication caller) {
        String role = request == null ? null : request.get("role");
        if (role == null || !ROLES.contains(role)) {
            return error(HttpStatus.BAD_REQUEST, "role must be ROLE_ADMIN or ROLE_USER");
        }
        if (caller != null && username.equals(caller.getName())) {
            return error(HttpStatus.BAD_REQUEST, "You cannot change your own role");
        }
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            return error(HttpStatus.NOT_FOUND, "User not found");
        }
        if (ADMIN.equals(user.getRole()) && USER.equals(role) && userRepository.countByRole(ADMIN) <= 1) {
            return error(HttpStatus.CONFLICT, "Cannot demote the last admin");
        }
        user.setRole(role);
        userRepository.save(user);
        return ResponseEntity.ok(view(user));
    }

    private static Map<String, Object> view(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("role", u.getRole());
        return m;
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("status", status.value(), "message", message));
    }
}
