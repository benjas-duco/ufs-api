package cl.lowcost.ufs.orders.Services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import lombok.extern.slf4j.Slf4j;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Pide los nicknames actuales al microservicio de usuarios por la red interna de Docker.
@Slf4j
@Service
public class UsersClient {

    record UserSummary(UUID id, String nickname) {}

    private final RestClient http;

    public UsersClient(@Value("${users.url}") String baseUrl) {
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    // Nicknames actuales por id de usuario. Si el servicio de usuarios no responde devuelve un mapa vacío
    // (las compras igual se muestran, con un nombre de reemplazo) para no romper una compra ya hecha.
    public Map<UUID, String> nicknames(Collection<UUID> ids) {
        List<UUID> distinct = ids.stream().distinct().toList();
        if (distinct.isEmpty()) {
            return Map.of();
        }
        try {
            List<UserSummary> list = http.get()
                    .uri(uri -> uri.path("/internal/users").queryParam("ids", distinct).build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<UserSummary>>() {});
            Map<UUID, String> result = new HashMap<>();
            if (list != null) {
                list.forEach(u -> result.put(u.id(), u.nickname()));
            }
            return result;
        } catch (RestClientException e) {
            log.warn("No se pudieron obtener los nicknames: {}", e.getMessage());
            return Map.of();
        }
    }
}
