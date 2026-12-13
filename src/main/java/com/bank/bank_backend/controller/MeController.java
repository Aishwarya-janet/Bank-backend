package com.bank.bank_backend.controller;

import com.bank.bank_backend.dto.user.UserProfileResponse;
import com.bank.bank_backend.security.CustomUserDetails;
import com.bank.bank_backend.service.UserProfileService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
@Tag(name = "Current user")
public class MeController {

    private final UserProfileService profileService;

    public MeController(UserProfileService profileService) {
        this.profileService = profileService;
    }

    /** Works for every role. Handy to test that your token is accepted. */
    @GetMapping
    public UserProfileResponse me(@AuthenticationPrincipal CustomUserDetails user) {
        return profileService.getProfile(user.getUserId());
    }
}