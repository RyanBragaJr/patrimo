package io.github.ryanbragajr.patrimo.reserva;

import io.github.ryanbragajr.patrimo.ativo.Ativo;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

// Público: o histórico lê as retiradas de cada item
public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    // Sem ativoId, as de todos os itens
    @EntityGraph(attributePaths = {"ativo", "pessoa"})
    @Query("""
            select r from Reserva r
            where (:soAtivas = false or r.status = io.github.ryanbragajr.patrimo.reserva.StatusReserva.ATIVA)
              and (:ativoId is null or r.ativo.id = :ativoId)
            """)
    Page<Reserva> listar(boolean soAtivas, Long ativoId, Pageable pagina);

    @EntityGraph(attributePaths = {"ativo", "pessoa"})
    Page<Reserva> findByPessoaId(Long pessoaId, Pageable pagina);

    // A mesma conta da exclusion constraint: [inicio, ate) se sobrepõe a [r.inicio, r.bloqueadoAte) de outra reserva ativa
    @EntityGraph(attributePaths = {"ativo", "pessoa"})
    @Query("""
            select r from Reserva r
            where r.ativo.id = :ativoId
              and r.status = io.github.ryanbragajr.patrimo.reserva.StatusReserva.ATIVA
              and r.inicio < :ate and r.bloqueadoAte > :inicio
            order by r.inicio
            """)
    List<Reserva> conflitantes(Long ativoId, Instant inicio, Instant ate);

    // O painel do dia: o que começa ou termina hoje, mais o que foi retirado e devia ter voltado antes de hoje
    @EntityGraph(attributePaths = {"ativo", "ativo.categoria", "pessoa"})
    @Query("""
            select r from Reserva r
            where r.status <> io.github.ryanbragajr.patrimo.reserva.StatusReserva.CANCELADA
              and ((r.inicio >= :inicio and r.inicio < :fim)
                   or (r.fim >= :inicio and r.fim < :fim)
                   or (r.status = io.github.ryanbragajr.patrimo.reserva.StatusReserva.ATIVA
                       and r.retiradaEm is not null and r.fim < :inicio))
            """)
    List<Reserva> doDia(Instant inicio, Instant fim);

    // Reserváveis, não baixados e sem reserva ativa que prenda o intervalo (a folga já vem somada em :ate).
    // join fetch em vez de @EntityGraph: o grafo deste repositório seria montado sobre Reserva, não sobre Ativo.
    @Query("""
            select a from Ativo a join fetch a.categoria
            where a.reservavel = true
              and a.status <> io.github.ryanbragajr.patrimo.ativo.StatusAtivo.BAIXADO
              and (:categoriaId is null or a.categoria.id = :categoriaId)
              and not exists (
                  select 1 from Reserva r
                  where r.ativo = a
                    and r.status = io.github.ryanbragajr.patrimo.reserva.StatusReserva.ATIVA
                    and r.inicio < :ate and r.bloqueadoAte > :inicio)
            order by a.nome
            """)
    List<Ativo> disponiveis(Long categoriaId, Instant inicio, Instant ate);

    // A agenda mostra o que ocupa (ou ocupou) o item; as canceladas ficam de fora
    @EntityGraph(attributePaths = {"ativo", "pessoa"})
    @Query("""
            select r from Reserva r
            where r.ativo.id = :ativoId
              and r.status <> io.github.ryanbragajr.patrimo.reserva.StatusReserva.CANCELADA
              and r.inicio < :ate and r.fim > :de
            order by r.inicio
            """)
    List<Reserva> agenda(Long ativoId, Instant de, Instant ate);

    Optional<Reserva> findByAtivoIdAndStatusAndRetiradaEmIsNotNull(Long ativoId, StatusReserva status);

    List<Reserva> findByAtivoIdAndStatusAndRetiradaEmIsNull(Long ativoId, StatusReserva status);

    @EntityGraph(attributePaths = "pessoa")
    List<Reserva> findByAtivoIdAndRetiradaEmIsNotNullOrderByRetiradaEm(Long ativoId);
}
