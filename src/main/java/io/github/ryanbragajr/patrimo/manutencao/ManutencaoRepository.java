package io.github.ryanbragajr.patrimo.manutencao;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

// Público: o histórico lê os consertos de cada item
public interface ManutencaoRepository extends JpaRepository<Manutencao, Long> {

    @Override
    @EntityGraph(attributePaths = "ativo")
    Page<Manutencao> findAll(Pageable pagina);

    @EntityGraph(attributePaths = "ativo")
    Page<Manutencao> findByFechadaEmIsNull(Pageable pagina);

    List<Manutencao> findByAtivoIdOrderByAbertaEm(Long ativoId);
}
