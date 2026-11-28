package cl.lowcost.ufs.users.Services;

import cl.lowcost.ufs.users.DTOs.AuthResponse;
import cl.lowcost.ufs.users.DTOs.LoginRequest;
import cl.lowcost.ufs.users.DTOs.RefreshRequest;
import cl.lowcost.ufs.users.DTOs.RegisterRequest;
import cl.lowcost.ufs.users.DTOs.UserResponse;
import cl.lowcost.ufs.users.Models.RefreshToken;
import cl.lowcost.ufs.users.Models.Roles;
import cl.lowcost.ufs.users.Models.User;
import cl.lowcost.ufs.users.Repos.RefreshTokenRepository;
import cl.lowcost.ufs.users.Repos.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwt;
    private final long refreshDays;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserRepository users, RefreshTokenRepository refreshTokens,
                       PasswordEncoder passwordEncoder, JwtService jwt,
                       @Value("${jwt.refresh-days:14}") long refreshDays) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwt = jwt;
        this.refreshDays = refreshDays;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = normalize(req.email());
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese correo ya está registrado");
        }
        String nickname = (req.nickname() == null || req.nickname().isBlank())
                ? defaultNickname(email)
                : req.nickname().trim();

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setNickname(nickname);
        user.setRole(Roles.USER);
        users.save(user);
        return issue(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user = users.findByEmail(normalize(req.email()))
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));
        return issue(user);
    }

    // Cada refresh token sirve una sola vez: al usarlo se borra y se entrega uno nuevo.
    // Además el rol se vuelve a leer de la base de datos, así que un cambio de rol se aplica aquí.
    @Transactional
    public AuthResponse refresh(RefreshRequest req) {
        RefreshToken stored = refreshTokens.findByTokenHash(hash(req.refreshToken()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token inválido"));
        refreshTokens.delete(stored);
        if (stored.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token vencido, inicia sesión de nuevo");
        }
        User user = users.findById(stored.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
        return issue(user);
    }

    @Transactional
    public void logout(RefreshRequest req) {
        refreshTokens.findByTokenHash(hash(req.refreshToken())).ifPresent(refreshTokens::delete);
    }

    private AuthResponse issue(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String rawRefresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken stored = new RefreshToken();
        stored.setTokenHash(hash(rawRefresh));
        stored.setUserId(user.getId());
        stored.setExpiresAt(Instant.now().plus(Duration.ofDays(refreshDays)));
        refreshTokens.save(stored);

        return new AuthResponse(jwt.createAccessToken(user), rawRefresh, "Bearer",
                jwt.expiresInSeconds(), UserResponse.from(user));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String defaultNickname(String email) {
        String local = email.substring(0, email.indexOf('@'));
        return local.length() > 30 ? local.substring(0, 30) : local;
    }

    private static String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
