package cl.lowcost.ufs.orders.Services;

import cl.lowcost.ufs.orders.DTOs.FigureResponse;
import cl.lowcost.ufs.orders.DTOs.ReserveResult;
import cl.lowcost.ufs.orders.DTOs.StockLine;
import cl.lowcost.ufs.orders.DTOs.StockRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// Habla con el microservicio de catálogo por la red interna de Docker.
// Si el catálogo no responde, lanza RestClientException (el handler la convierte en 503).
@Service
public class CatalogClient {

    private final RestClient http;

    public CatalogClient(@Value("${catalog.url}") String baseUrl) {
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    // Devuelve las figuras por id (incluye las DELETED). Las que no existan no vienen en el mapa.
    public Map<Integer, FigureResponse> figuresByIds(Collection<Integer> ids) {
        List<Integer> distinct = ids.stream().distinct().toList();
        if (distinct.isEmpty()) {
            return Map.of();
        }
        List<FigureResponse> list = http.get()
                .uri(uri -> uri.path("/internal/figures").queryParam("ids", distinct).build())
                .retrieve()
                .body(new ParameterizedTypeReference<List<FigureResponse>>() {});
        if (list == null) {
            return Map.of();
        }
        return list.stream().collect(Collectors.toMap(FigureResponse::id, Function.identity()));
    }

    // Valida y descuenta el stock de todas las líneas (todo o nada)
    public ReserveResult reserve(List<StockLine> lines) {
        return http.post()
                .uri("/internal/figures/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new StockRequest(lines))
                .retrieve()
                .body(ReserveResult.class);
    }

    // Devuelve stock reservado (solo si la compra falló después de reservar)
    public void release(List<StockLine> lines) {
        if (lines.isEmpty()) {
            return;
        }
        http.post()
                .uri("/internal/figures/release")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new StockRequest(lines))
                .retrieve()
                .toBodilessEntity();
    }
}
