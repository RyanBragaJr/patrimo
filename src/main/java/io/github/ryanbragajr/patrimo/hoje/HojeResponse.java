package io.github.ryanbragajr.patrimo.hoje;

import java.time.LocalDate;
import java.util.List;

/**
 * O painel do dia do gestor.
 *
 * @param noConserto quantos itens estão no conserto agora: o conserto não tem data prevista de volta, então entra
 *                   como contagem, não como linha com horário
 */
public record HojeResponse(LocalDate dia, List<MovimentoDoDia> movimentos, long noConserto) {
}
