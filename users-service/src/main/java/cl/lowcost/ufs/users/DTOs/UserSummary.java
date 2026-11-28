package cl.lowcost.ufs.users.DTOs;

import java.util.UUID;

// Lo mínimo que otros microservicios necesitan saber de un usuario
public record UserSummary(UUID id, String nickname) {
}
