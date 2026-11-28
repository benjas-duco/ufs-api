package cl.lowcost.ufs.users.Controllers;

import cl.lowcost.ufs.users.DTOs.NicknameRequest;
import cl.lowcost.ufs.users.DTOs.UserResponse;
import cl.lowcost.ufs.users.Services.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final UserService userService;

    @GetMapping
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return userService.me(UUID.fromString(jwt.getSubject()));
    }

    @PutMapping
    public UserResponse updateNickname(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NicknameRequest req) {
        return userService.updateNickname(UUID.fromString(jwt.getSubject()), req.nickname());
    }
}
