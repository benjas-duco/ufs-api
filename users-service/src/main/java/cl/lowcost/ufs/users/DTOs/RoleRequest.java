package cl.lowcost.ufs.users.DTOs;

import cl.lowcost.ufs.users.Models.Roles;
import jakarta.validation.constraints.NotNull;

public record RoleRequest(@NotNull Roles role) {
}
