package cl.lowcost.ufs.catalog.Controllers;

import cl.lowcost.ufs.catalog.Services.FigureService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tags")
@RequiredArgsConstructor
public class TagController {

    private final FigureService figureService;

    // Público: todos los tags que existen, en orden alfabético
    @GetMapping
    public List<String> list() {
        return figureService.listTags();
    }
}
