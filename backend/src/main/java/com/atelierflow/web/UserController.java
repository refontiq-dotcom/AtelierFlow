package com.atelierflow.web;

import com.atelierflow.dto.AuthDtos.UserSummary;
import com.atelierflow.dto.UserDtos.UpdateProfileRequest;
import com.atelierflow.dto.UserDtos.UpdateWorkshopRequest;
import com.atelierflow.dto.WorkshopDtos.CreateUserRequest;
import com.atelierflow.dto.WorkshopDtos.UpdateUserRequest;
import com.atelierflow.dto.WorkshopDtos.UserResponse;
import com.atelierflow.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/self")
    public UserSummary me() {
        return userService.getCurrentUser();
    }

    @PatchMapping("/self")
    public UserSummary updateMe(@Valid @RequestBody UpdateProfileRequest req) {
        return userService.updateCurrentUser(req);
    }

    @PatchMapping("/self/workshop")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public UserSummary updateMyWorkshop(@Valid @RequestBody UpdateWorkshopRequest req) {
        return userService.updateCurrentUserWorkshop(req);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER')")
    public List<UserResponse> list() {
        return userService.listWorkshopUsers();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(req));
    }

    @PatchMapping("/{id:uuid}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public UserResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest req) {
        return userService.updateUser(id, req);
    }

    @DeleteMapping("/{id:uuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public void delete(@PathVariable UUID id) {
        userService.deleteUser(id);
    }
}
