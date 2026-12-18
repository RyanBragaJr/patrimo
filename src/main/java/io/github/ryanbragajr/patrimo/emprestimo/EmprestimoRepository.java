package io.github.ryanbragajr.patrimo.emprestimo;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

// Público: o conserto e a baixa fecham o empréstimo aberto do item, e o histórico lê todos
public interface EmprestimoRepository extends JpaRepository<Emprestimo, Long> {

    // Sem ativoId, os de todos os itens. O EntityGraph traz item e pessoa no mesmo SELECT (sem uma consulta extra por linha)
    @EntityGraph(attributePaths = {"ativo", "pessoa"})
    @Query("""
            select e from Emprestimo e
            where (:soAbertos = false or e.devolvidoEm is null)
              and (:ativoId is null or e.ativo.id = :ativoId)
            """)
    Page<Emprestimo> listar(boolean soAbertos, Long ativoId, Pageable pagina);

    @EntityGraph(attributePaths = {"ativo", "pessoa"})
    Page<Emprestimo> findByPessoaId(Long pessoaId, Pageable pagina);

    @EntityGraph(attributePaths = {"ativo", "pessoa"})
    @Query("""
            select e from Emprestimo e
            where e.devolvidoEm is null and e.devolucaoPrevista < :hoje
            order by e.devolucaoPrevista
            """)
    List<Emprestimo> atrasados(LocalDate hoje);

    // O painel do dia: o que vence hoje ou já venceu, mais o que saiu ou voltou hoje ([inicio, fim) é o dia em São Paulo)
    @EntityGraph(attributePaths = {"ativo", "ativo.categoria", "pessoa"})
    @Query("""
            select e from Emprestimo e
            where (e.devolvidoEm is null and e.devolucaoPrevista <= :hoje)
               or (e.retiradoEm >= :inicio and e.retiradoEm < :fim)
               or (e.devolvidoEm >= :inicio and e.devolvidoEm < :fim)
            """)
    List<Emprestimo> doDia(LocalDate hoje, Instant inicio, Instant fim);

    Optional<Emprestimo> findByAtivoIdAndDevolvidoEmIsNull(Long ativoId);

    @EntityGraph(attributePaths = "pessoa")
    List<Emprestimo> findByAtivoIdOrderByRetiradoEm(Long ativoId);
}
