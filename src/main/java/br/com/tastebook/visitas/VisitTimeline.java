package br.com.tastebook.visitas;

import br.com.tastebook.comum.Cursor;
import br.com.tastebook.comum.CursorPage;
import br.com.tastebook.restaurantes.RestaurantCatalog;
import br.com.tastebook.visitas.domain.Visit;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class VisitTimeline {

    private static final String SCOPE = "all-visits";

    private final VisitRepository repository;
    private final VisitAssembler assembler;
    private final RestaurantCatalog restaurantCatalog;

    @Transactional(readOnly = true)
    public CursorPage<VisitInfo> latest(String cursor, int size) {
        Cursor position = Cursor.decode(cursor, SCOPE);
        List<Visit> visits = repository.findVisibleBefore(position.createdAt(), position.id(), size + 1);
        return CursorPage.from(
                visits,
                size,
                SCOPE,
                visit -> new Cursor(visit.getCreatedAt(), visit.getId()),
                page -> assembler.assemble(page, restaurantCatalog.findAllActive(
                        page.stream().map(Visit::getRestaurantId).collect(Collectors.toSet()))));
    }

}
