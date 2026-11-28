package cl.lowcost.ufs.users.Controllers;

import cl.lowcost.ufs.users.DTOs.RoleRequest;
import cl.lowcost.ufs.users.DTOs.UserResponse;
import cl.lowcost.ufs.users.Services.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

// Solo ADMIN (regla en SecurityConfig)
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    public List<UserResponse> list() {
        return userService.listAll();
    }

    // Convierte a un usuario en SHIPPER, o lo devuelve a USER. El rol ADMIN no se puede otorgar.
    @PutMapping("/{id}/role")
    public UserResponse setRole(@PathVariable UUID id, @Valid @RequestBody RoleRequest req) {
        return userService.setRole(id, req.role());
    }
}
