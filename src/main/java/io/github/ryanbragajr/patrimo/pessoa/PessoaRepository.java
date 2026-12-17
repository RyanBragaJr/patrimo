package io.github.ryanbragajr.patrimo.pessoa;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

// Público: o empréstimo busca a pessoa por aqui
public interface PessoaRepository extends JpaRepository<Pessoa, Long> {

    // Mesmo esquema da busca de ativos: o padrão chega pronto de Texto.padraoDeBusca. O e-mail já é gravado em minúsculas.
    @Query("""
            select p from Pessoa p
            where :padrao is null or lower(p.nome) like :padrao or p.email like :padrao
            """)
    Page<Pessoa> buscar(String padrao, Pageable pagina);

    Optional<Pessoa> findByEmail(String email);
}
