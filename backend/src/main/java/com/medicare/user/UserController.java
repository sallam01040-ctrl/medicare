package com.medicare.user;

import com.medicare.common.storage.PhotoStorageService;
import com.medicare.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Authenticated user account, password, and profile photo management")
public class UserController {

    private final UserProfileService userProfileService;

    public UserController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user profile")
    public UserDto getMe(@AuthenticationPrincipal AuthenticatedUser user) {
        return userProfileService.getMe(user.getUserId());
    }

    @PutMapping("/me")
    @Operation(summary = "Update current user name, phone, and preferred language")
    public UserDto updateMe(@AuthenticationPrincipal AuthenticatedUser user,
                            @Valid @RequestBody UpdateProfileRequest request) {
        return userProfileService.updateMe(user.getUserId(), request);
    }

    @PostMapping("/me/change-password")
    @Operation(summary = "Change current user password and revoke existing refresh tokens")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal AuthenticatedUser user,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        userProfileService.changePassword(user.getUserId(), request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/me/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload or replace profile photo (JPEG, PNG, WebP up to 2 MB)")
    public UserDto uploadPhoto(@AuthenticationPrincipal AuthenticatedUser user,
                               @RequestParam("file") MultipartFile file) {
        return userProfileService.uploadPhoto(user.getUserId(), file);
    }

    @DeleteMapping("/me/photo")
    @Operation(summary = "Delete current profile photo")
    public UserDto deletePhoto(@AuthenticationPrincipal AuthenticatedUser user) {
        return userProfileService.deletePhoto(user.getUserId());
    }

    @GetMapping("/{id}/photo")
    @Operation(summary = "Download authorized user profile photo")
    public ResponseEntity<Resource> getPhoto(@PathVariable UUID id,
                                             @AuthenticationPrincipal AuthenticatedUser viewer) {
        PhotoStorageService.StoredPhoto stored = userProfileService.loadUserPhoto(id, viewer);
        return ResponseEntity.ok()
                .contentType(stored.mediaType())
                .cacheControl(CacheControl.maxAge(5, TimeUnit.MINUTES).cachePrivate())
                .body(stored.resource());
    }
}
