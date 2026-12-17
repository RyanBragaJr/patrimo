package io.github.ryanbragajr.patrimo.ativo;

import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Placa de carro ou moto. Recebe o que a pessoa digitou ("abc-1d23", " ABC1D23 ") e devolve a placa
 * no formato que fica gravado no banco: 7 caracteres, maiúsculos, sem hífen nem espaço.
 *
 * <p>Parte do Ryan na fase 1: as duas ESCOLHAS abaixo decidem como o sistema trata a placa antiga.
 * Os testes em PlacaTest valem para qualquer combinação delas.
 */
final class Placa {

    // ESCOLHA 1: aceitar também a placa antiga (ABC1234), além da Mercosul (ABC1D23)?
    //   true:  carros e motos que ainda usam a placa cinza podem ser cadastrados (ela continua valendo;
    //          só é trocada em casos como mudança de município ou placa danificada).
    //   false: só Mercosul; um veículo com placa antiga não consegue ser cadastrado.
    static final boolean ACEITA_PLACA_ANTIGA = true; // escolha do Ryan: frotas ainda têm carros com a placa cinza

    // ESCOLHA 2: gravar a placa antiga já convertida para Mercosul? (só faz diferença se a ESCOLHA 1 for true)
    //   A conversão oficial troca o 5º caractere, um número, por uma letra: 0→A, 1→B … 9→J. ABC1234 vira ABC1C34.
    //   true:  o mesmo carro não entra duas vezes (uma com a placa antiga e outra com a nova),
    //          mas a tela mostra uma placa diferente da que está no carro.
    //   false: grava igual à do carro; o mesmo veículo poderia ser cadastrado de novo depois de trocar a placa.
    static final boolean CONVERTE_ANTIGA_PARA_MERCOSUL = false; // escolha do Ryan: a tela mostra a placa que está no carro

    private static final Pattern MERCOSUL = Pattern.compile("[A-Z]{3}[0-9][A-Z][0-9]{2}");
    private static final Pattern ANTIGA = Pattern.compile("[A-Z]{3}[0-9]{4}");

    private Placa() {
    }

    static String normalizar(String digitada) {
        String placa = digitada.strip().replace("-", "").replace(" ", "").toUpperCase(Locale.ROOT);
        if (MERCOSUL.matcher(placa).matches()) {
            return placa;
        }
        if (ACEITA_PLACA_ANTIGA && ANTIGA.matcher(placa).matches()) {
            return CONVERTE_ANTIGA_PARA_MERCOSUL ? paraMercosul(placa) : placa;
        }
        String formatos = ACEITA_PLACA_ANTIGA ? "ABC1D23 ou ABC-1234" : "ABC1D23";
        throw new RegraVioladaException("Placa inválida: '" + digitada.strip() + "'. Use o formato " + formatos + ".");
    }

    // ABC1234 → ABC1C34: o 5º caractere (um dígito) vira a letra da mesma posição no alfabeto (0→A … 9→J)
    static String paraMercosul(String antiga) {
        char letra = (char) ('A' + (antiga.charAt(4) - '0'));
        return antiga.substring(0, 4) + letra + antiga.substring(5);
    }
}
