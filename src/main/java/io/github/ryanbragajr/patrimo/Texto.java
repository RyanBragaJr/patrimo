package io.github.ryanbragajr.patrimo;

import java.util.Locale;

/** Limpeza de texto que chega do usuário, usada por todos os serviços. */
public final class Texto {

    private Texto() {
    }

    /** Tira os espaços das pontas; vazio ou só espaços vira nulo, para o banco não guardar "   ". */
    public static String limpoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    /**
     * "Dell" vira "%dell%", pronto para o like das buscas; sem busca, nulo (não filtra).
     * O padrão chega pronto na consulta de propósito: montado lá dentro com concat(), o Hibernate mandava
     * o nulo como bytea e o Postgres recusava (o bug da fase 1).
     */
    public static String padraoDeBusca(String busca) {
        String texto = limpoOuNulo(busca);
        return texto == null ? null : "%" + texto.toLowerCase(Locale.ROOT) + "%";
    }
}
