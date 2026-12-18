package io.github.ryanbragajr.patrimo.manutencao;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

// Público: o histórico lê os consertos de cada item
public interface ManutencaoRepository extends JpaRepository<Manutencao, Long> {

    // Sem ativoId, os de todos os itens
    @EntityGraph(attributePaths = "ativo")
    @Query("""
            select m from Manutencao m
            where (:soAbertas = false or m.fechadaEm is null)
              and (:ativoId is null or m.ativo.id = :ativoId)
            """)
    Page<Manutencao> listar(boolean soAbertas, Long ativoId, Pageable pagina);

    List<Manutencao> findByAtivoIdOrderByAbertaEm(Long ativoId);
}
