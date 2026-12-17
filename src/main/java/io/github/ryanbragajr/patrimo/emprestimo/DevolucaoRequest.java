package io.github.ryanbragajr.patrimo.emprestimo;

import jakarta.validation.constraints.Size;

/** O corpo da devolução é opcional: só serve para anotar como o item voltou ("tela com um risco"). */
public record DevolucaoRequest(@Size(max = 500) String observacao) {
}
