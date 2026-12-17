package io.github.ryanbragajr.patrimo.ativo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** A tabela de transições inteira, as 16 combinações. Se alguém mudar uma regra, este teste aponta qual. */
class StatusAtivoTest {

    @ParameterizedTest(name = "{0} → {1}: {2}")
    @CsvSource({
            "DISPONIVEL,    DISPONIVEL,    false",
            "DISPONIVEL,    EM_USO,        true",  // emprestar
            "DISPONIVEL,    EM_MANUTENCAO, true",  // abrir conserto
            "DISPONIVEL,    BAIXADO,       true",  // dar baixa
            "EM_USO,        DISPONIVEL,    true",  // devolver
            "EM_USO,        EM_USO,        false", // já está emprestado
            "EM_USO,        EM_MANUTENCAO, true",  // escolha 1 do Ryan: quebrou com a pessoa
            "EM_USO,        BAIXADO,       true",  // escolha 2 do Ryan: perdido ou roubado com a pessoa
            "EM_MANUTENCAO, DISPONIVEL,    true",  // voltou consertado
            "EM_MANUTENCAO, EM_USO,        false", // não se empresta item que está no conserto
            "EM_MANUTENCAO, EM_MANUTENCAO, false",
            "EM_MANUTENCAO, BAIXADO,       true",  // não teve conserto
            "BAIXADO,       DISPONIVEL,    false", // escolha 3 do Ryan: a baixa é definitiva
            "BAIXADO,       EM_USO,        false",
            "BAIXADO,       EM_MANUTENCAO, false",
            "BAIXADO,       BAIXADO,       false"
    })
    void tabelaDeTransicoes(StatusAtivo de, StatusAtivo para, boolean pode) {
        assertThat(de.podeIrPara(para)).isEqualTo(pode);
    }
}
