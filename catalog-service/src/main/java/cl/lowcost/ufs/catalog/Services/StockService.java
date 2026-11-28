package cl.lowcost.ufs.catalog.Services;

import cl.lowcost.ufs.catalog.DTOs.FigureResponse;
import cl.lowcost.ufs.catalog.DTOs.ReserveResult;
import cl.lowcost.ufs.catalog.DTOs.ReservedLine;
import cl.lowcost.ufs.catalog.DTOs.StockLine;
import cl.lowcost.ufs.catalog.DTOs.StockRequest;
import cl.lowcost.ufs.catalog.Models.Figure;
import cl.lowcost.ufs.catalog.Models.States;
import cl.lowcost.ufs.catalog.Repos.FigureRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// Operaciones internas que usa el microservicio de pedidos (no se publican en el gateway)
@Service
@RequiredArgsConstructor
public class StockService {

    private final FigureRepository figures;

    @Transactional(readOnly = true)
    public List<FigureResponse> byIds(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return figures.findAllById(ids).stream().map(FigureResponse::from).toList();
    }

    // Valida y descuenta el stock de todas las líneas de una vez (todo o nada).
    @Transactional
    public ReserveResult reserve(StockRequest req) {
        Map<Integer, Figure> locked = lock(req);

        List<String> problems = new ArrayList<>();
        for (StockLine line : req.items()) {
            Figure f = locked.get(line.figureId());
            if (f == null) {
                problems.add("La figura " + line.figureId() + " no existe");
            } else if (!f.getState().isPurchasable()) {
                problems.add("'" + f.getName() + "' ya no está disponible para la compra");
            } else if (f.getState().needsStock() && f.getUnits() < line.units()) {
                problems.add("Solo quedan " + f.getUnits() + " unidades de '" + f.getName() + "'");
            }
        }
        if (!problems.isEmpty()) {
            return new ReserveResult(false, problems, List.of());
        }

        List<ReservedLine> lines = new ArrayList<>();
        for (StockLine line : req.items()) {
            Figure f = locked.get(line.figureId());
            boolean deduct = f.getState().needsStock();
            if (deduct) {
                f.setUnits(f.getUnits() - line.units());
                if (f.getUnits() == 0) {
                    f.setState(States.UNAVAILABLE);
                }
            }
            lines.add(new ReservedLine(f.getId(), line.units(), f.getPrice(), deduct, FigureResponse.from(f)));
        }
        return new ReserveResult(true, List.of(), lines);
    }

    // Compensación: devuelve stock si la compra falló después de reservarlo.
    @Transactional
    public void release(StockRequest req) {
        Map<Integer, Figure> locked = lock(req);
        for (StockLine line : req.items()) {
            Figure f = locked.get(line.figureId());
            if (f == null) {
                continue;
            }
            int before = f.getUnits();
            f.setUnits(before + line.units());
            if (before == 0 && f.getState() == States.UNAVAILABLE) {
                f.setState(States.AVAILABLE);
            }
        }
    }

    // Bloquea las filas para que dos compras a la vez no vendan el mismo stock
    private Map<Integer, Figure> lock(StockRequest req) {
        List<Integer> ids = req.items().stream().map(StockLine::figureId).distinct().toList();
        return figures.findAllByIdForUpdate(ids).stream()
                .collect(Collectors.toMap(Figure::getId, Function.identity()));
    }
}
