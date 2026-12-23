package br.com.tastebook.visitas;

import br.com.tastebook.visitas.domain.Visit;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface VisitRepository extends JpaRepository<Visit, UUID> {
}
