package io.github.ryanbragajr.patrimo.ativo;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

// Público desde a fase 2: os pacotes de empréstimo, conserto, baixa e histórico buscam o item por aqui
public interface AtivoRepository extends JpaRepository<Ativo, Long> {

    // Filtro nulo = não filtra. O EntityGraph traz a categoria no mesmo SELECT (sem uma consulta extra por linha).
    // O padrão chega pronto do serviço ("%texto%", minúsculo): usado direto no like, o Hibernate sabe que é texto
    // mesmo quando vem nulo. Dentro de concat() ele mandava o nulo como bytea, e o lower() do Postgres dava erro.
    @EntityGraph(attributePaths = "categoria")
    @Query("""
            select a from Ativo a
            where (:categoriaId is null or a.categoria.id = :categoriaId)
              and (:status is null or a.status = :status)
              and (:padrao is null
                   or lower(a.nome) like :padrao
                   or lower(a.codigo) like :padrao
                   or lower(a.placa) like :padrao
                   or lower(a.numeroSerie) like :padrao)
            """)
    Page<Ativo> buscar(Long categoriaId, StatusAtivo status, String padrao, Pageable pagina);

    Optional<Ativo> findByPlaca(String placa);

    // O link do QR (/a/PAT-000123): o código vem de uma sequência própria, não é o id
    @EntityGraph(attributePaths = "categoria")
    Optional<Ativo> findByCodigo(String codigo);

    long countByStatus(StatusAtivo status);

    // O patrimônio numa data: comprado até ela e ainda não baixado nela. A categoria vem no mesmo SELECT.
    @Query("""
            select a from Ativo a join fetch a.categoria
            where a.dataAquisicao <= :em
              and (a.baixadoEm is null or a.baixadoEm >= :fimDoDia)
            order by a.codigo
            """)
    List<Ativo> noPatrimonio(LocalDate em, Instant fimDoDia);
}
