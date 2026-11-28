package cl.lowcost.ufs.users.DTOs;

// accessToken va en el header "Authorization: Bearer <accessToken>" de cada petición.
// expiresIn son los segundos que dura el accessToken; luego se renueva con el refreshToken.
public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        UserResponse user) {
}
