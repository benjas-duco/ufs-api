package cl.lowcost.ufs.catalog.Controllers;

import cl.lowcost.ufs.catalog.DTOs.FigureResponse;
import cl.lowcost.ufs.catalog.DTOs.ReserveResult;
import cl.lowcost.ufs.catalog.DTOs.StockRequest;
import cl.lowcost.ufs.catalog.Services.StockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// SOLO para otros microservicios: el gateway no publica /internal, así que desde fuera no se llega.
@RestController
@RequestMapping("/internal/figures")
@RequiredArgsConstructor
public class InternalFigureController {

    private final StockService stockService;

    // Incluye figuras DELETED (las compras antiguas las siguen mostrando)
    @GetMapping
    public List<FigureResponse> byIds(@RequestParam List<Integer> ids) {
        return stockService.byIds(ids);
    }

    @PostMapping("/reserve")
    public ReserveResult reserve(@Valid @RequestBody StockRequest req) {
        return stockService.reserve(req);
    }

    @PostMapping("/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@Valid @RequestBody StockRequest req) {
        stockService.release(req);
    }
}
