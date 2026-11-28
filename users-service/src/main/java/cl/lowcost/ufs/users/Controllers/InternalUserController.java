package cl.lowcost.ufs.users.Controllers;

import cl.lowcost.ufs.users.DTOs.UserSummary;
import cl.lowcost.ufs.users.Services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

// SOLO para otros microservicios: el gateway no publica /internal, así que desde fuera no se llega.
@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final UserService userService;

    @GetMapping
    public List<UserSummary> byIds(@RequestParam List<UUID> ids) {
        return userService.summaries(ids);
    }
}
