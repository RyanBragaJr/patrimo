package io.github.ryanbragajr.patrimo.pessoa;

public record PessoaResponse(Long id, String nome, String email, String setor) {

    public static PessoaResponse de(Pessoa pessoa) {
        return new PessoaResponse(pessoa.getId(), pessoa.getNome(), pessoa.getEmail(), pessoa.getSetor());
    }
}
