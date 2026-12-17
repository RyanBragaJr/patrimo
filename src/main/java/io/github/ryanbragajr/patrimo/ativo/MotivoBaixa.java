package io.github.ryanbragajr.patrimo.ativo;

/** Por que o item saiu do patrimônio. */
public enum MotivoBaixa {
    VENDA("venda"),
    DESCARTE("descarte"),
    PERDA("perda"),
    ROUBO("roubo"),
    /** Só pelo fechamento de um conserto: assim toda baixa sem conserto tem o conserto que a justifica. */
    SEM_CONSERTO("falta de conserto");

    private final String rotulo;

    MotivoBaixa(String rotulo) {
        this.rotulo = rotulo;
    }

    /** Como o motivo aparece numa frase: "baixa por roubo". */
    public String rotulo() {
        return rotulo;
    }
}
