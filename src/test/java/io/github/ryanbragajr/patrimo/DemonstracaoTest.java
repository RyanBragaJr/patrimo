package io.github.ryanbragajr.patrimo;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * A empresa fictícia do compose.demo.yaml, carregada num Postgres novo. O SQL dela grava direto nas tabelas, sem passar
 * pelos serviços: estas são as regras deles que o banco sozinho não garante.
 */
@SpringBootTest(properties = "spring.flyway.locations=classpath:db/migration,filesystem:demo")
@Import(TestcontainersConfiguration.class)
class DemonstracaoTest {

    // Cada vez que um item esteve com alguém ou no conserto; sem fim, ainda está
    private static final String USOS = """
            with uso as (
                select ativo_id, 'emprestimo' as tipo, retirado_em as de, devolvido_em as ate from emprestimo
                union all
                select ativo_id, 'reserva', retirada_em, encerrada_em from reserva where retirada_em is not null
                union all
                select ativo_id, 'conserto', aberta_em, fechada_em from manutencao
            )
            """;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PasswordEncoder codificador;

    private List<String> textos(String consulta) {
        return jdbc.queryForList(consulta, String.class);
    }

    @Test
    void aSituacaoDeCadaItemBateComOHistorico() {
        assertThat(textos(USOS + """
                select a.nome from ativo a where a.status <> case
                    when a.baixado_em is not null then 'BAIXADO'
                    when exists (select from uso where ativo_id = a.id and ate is null and tipo = 'conserto') then 'EM_MANUTENCAO'
                    when exists (select from uso where ativo_id = a.id and ate is null) then 'EM_USO'
                    else 'DISPONIVEL' end
                """)).isEmpty();
        // E as quatro situações aparecem: senão, a conta acima passaria também com tudo disponível
        assertThat(textos("select distinct status from ativo"))
                .containsExactlyInAnyOrder("DISPONIVEL", "EM_USO", "EM_MANUTENCAO", "BAIXADO");
    }

    @Test
    void nenhumItemEstaEmDoisLugaresAoMesmoTempo() {
        assertThat(textos(USOS + """
                , numerado as (select *, row_number() over () as n from uso)
                select a.nome from numerado x join numerado y on x.ativo_id = y.ativo_id and x.n < y.n
                    and tstzrange(x.de, x.ate) && tstzrange(y.de, y.ate)
                join ativo a on a.id = x.ativo_id
                """)).isEmpty();
    }

    @Test
    void oQueAconteceuFicaEntreOCadastroEABaixaENuncaNoFuturo() {
        assertThat(textos(USOS + """
                select a.nome from uso join ativo a on a.id = uso.ativo_id
                where uso.de < a.criado_em or greatest(uso.de, uso.ate) > least(now(), a.baixado_em)
                    or (uso.ate is null and a.baixado_em is not null)
                """)).isEmpty();
    }

    @Test
    void itemReservavelSoSaiPorReservaEAReservaRespeitaAPolitica() {
        assertThat(textos("select a.nome from emprestimo e join ativo a on a.id = e.ativo_id where a.reservavel")).isEmpty();
        assertThat(textos("""
                select a.nome from reserva r join ativo a on a.id = r.ativo_id
                where not a.reservavel or r.fim - r.inicio > interval '3 days' or r.bloqueado_ate <> r.fim + interval '30 minutes'
                    or r.inicio > now() + interval '30 days'
                """)).isEmpty();
    }

    @Test
    void nenhumEmailDaDemonstracaoExisteDeVerdade() {
        assertThat(textos("select email from pessoa")).hasSize(8).allMatch(email -> email.endsWith(".example"));
    }

    @ParameterizedTest
    @CsvSource({"helena@empresa.example,GESTOR", "bruno@empresa.example,COLABORADOR"})
    void osLoginsDoReadmeFuncionam(String email, String papel) throws Exception {
        String hash = jdbc.queryForObject("""
                select senha_hash from usuario join pessoa on pessoa.id = pessoa_id where email = ? and papel = ? and ativo
                """, String.class, email, papel);

        assertThat(codificador.matches("patrimo-demonstracao", hash)).isTrue();
        assertThat(Files.readString(Path.of("README.md"))).contains(email, "patrimo-demonstracao");
    }
}
