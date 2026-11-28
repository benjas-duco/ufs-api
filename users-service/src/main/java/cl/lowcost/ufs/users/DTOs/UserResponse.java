package cl.lowcost.ufs.users.DTOs;

import cl.lowcost.ufs.users.Models.Roles;
import cl.lowcost.ufs.users.Models.User;

import java.util.UUID;

public record UserResponse(UUID id, String email, String nickname, Roles role) {

    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getNickname(), u.getRole());
    }
}
