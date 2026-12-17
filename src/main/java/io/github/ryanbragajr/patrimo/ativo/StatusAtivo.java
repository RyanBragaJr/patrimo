package io.github.ryanbragajr.patrimo.ativo;

/** Onde o item está agora. Toda mudança de status passa por {@link #podeIrPara}. */
public enum StatusAtivo {
    /** Na empresa, livre para empréstimo ou reserva. */
    DISPONIVEL("disponível"),
    /** Com alguém: emprestado ou retirado numa reserva. */
    EM_USO("em uso"),
    /** No conserto. */
    EM_MANUTENCAO("em manutenção"),
    /** Saiu do patrimônio (venda, descarte, perda, roubo ou sem conserto). Continua no banco por causa do histórico. */
    BAIXADO("baixado");

    private final String rotulo;

    StatusAtivo(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Como o status aparece numa frase: "o PAT-000001 está em manutenção". */
    public String rotulo() {
        return rotulo;
    }

    /** A tabela de transições, com as três escolhas do Ryan (17/12/2026). Cada linha está testada em StatusAtivoTest. */
    public boolean podeIrPara(StatusAtivo destino) {
        return switch (this) {
            case DISPONIVEL -> destino != DISPONIVEL;                // emprestar, abrir conserto ou dar baixa
            case EM_USO -> destino == DISPONIVEL                      // devolver
                    || destino == EM_MANUTENCAO                       // escolha 1: quebrou com a pessoa, vai direto para o conserto
                    || destino == BAIXADO;                            // escolha 2: perdido ou roubado com a pessoa, baixa direto
            case EM_MANUTENCAO -> destino == DISPONIVEL               // voltou consertado
                    || destino == BAIXADO;                            // não teve conserto
            case BAIXADO -> false;                                    // escolha 3: a baixa é definitiva
        };
    }
}
