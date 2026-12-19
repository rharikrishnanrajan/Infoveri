package com.legaldms.dmsbackend.web.user;

import com.legaldms.dmsbackend.domain.User;
import com.legaldms.dmsbackend.security.ClientIpResolver;
import com.legaldms.dmsbackend.security.UserPrincipal;
import com.legaldms.dmsbackend.service.UserService;
import com.legaldms.dmsbackend.web.CurrentUser;
import com.legaldms.dmsbackend.web.dto.ChangePasswordRequest;
import com.legaldms.dmsbackend.web.dto.LoginResponse;
import com.legaldms.dmsbackend.web.dto.SigningKeyRequest;
import com.legaldms.dmsbackend.web.dto.UpdateProfileRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @PutMapping
    public ResponseEntity<LoginResponse.UserDto> updateProfile(@Valid @RequestBody UpdateProfileRequest request,
                                                               Authentication authentication) {
        UserPrincipal principal = CurrentUser.require(authentication);
        User user = userService.updateProfile(principal.getId(), request.fullName());
        return ResponseEntity.ok(LoginResponse.UserDto.from(user));
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                               Authentication authentication,
                                               HttpServletRequest httpRequest) {
        UserPrincipal principal = CurrentUser.require(authentication);
        userService.changePassword(principal.getId(), request.currentPassword(), request.newPassword(),
                ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/signing-key")
    public ResponseEntity<LoginResponse.UserDto> updateSigningKey(@Valid @RequestBody SigningKeyRequest request,
                                                                  Authentication authentication,
                                                                  HttpServletRequest httpRequest) {
        UserPrincipal principal = CurrentUser.require(authentication);
        User user = userService.updateSigningKey(principal.getId(), request.publicKeyPem(),
                ClientIpResolver.resolve(httpRequest));
        return ResponseEntity.ok(LoginResponse.UserDto.from(user));
    }
}
