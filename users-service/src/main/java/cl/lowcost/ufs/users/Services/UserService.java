package cl.lowcost.ufs.users.Services;

import cl.lowcost.ufs.users.DTOs.UserResponse;
import cl.lowcost.ufs.users.DTOs.UserSummary;
import cl.lowcost.ufs.users.Models.Roles;
import cl.lowcost.ufs.users.Models.User;
import cl.lowcost.ufs.users.Repos.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository users;

    @Transactional(readOnly = true)
    public UserResponse me(UUID id) {
        return UserResponse.from(find(id));
    }

    @Transactional
    public UserResponse updateNickname(UUID id, String nickname) {
        User user = find(id);
        user.setNickname(nickname.trim());
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listAll() {
        return users.findAll(Sort.by("createdAt")).stream().map(UserResponse::from).toList();
    }

    // Solo existe un admin (el inicial): su rol no se puede otorgar ni cambiar.
    // El admin solo puede alternar a los demás entre USER y SHIPPER.
    // El cambio se nota en el token nuevo: cuando el usuario renueve su sesión o vuelva a iniciar sesión.
    @Transactional
    public UserResponse setRole(UUID targetId, Roles role) {
        if (role == Roles.ADMIN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo existe un admin: no se puede otorgar el rol ADMIN");
        }
        User user = find(targetId);
        if (user.getRole() == Roles.ADMIN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede cambiar el rol del admin");
        }
        user.setRole(role);
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public List<UserSummary> summaries(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return users.findAllById(ids).stream()
                .map(u -> new UserSummary(u.getId(), u.getNickname()))
                .toList();
    }

    private User find(UUID id) {
        return users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }
}
