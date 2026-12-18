package io.github.ryanbragajr.patrimo.usuario;

import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import io.github.ryanbragajr.patrimo.pessoa.PessoaRepository;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PessoaRepository pessoas;
    private final PasswordEncoder codificador;
    private final Tentativas tentativas;

    public UsuarioService(UsuarioRepository usuarios, PessoaRepository pessoas, PasswordEncoder codificador,
            Tentativas tentativas) {
        this.usuarios = usuarios;
        this.pessoas = pessoas;
        this.codificador = codificador;
        this.tentativas = tentativas;
    }

    public Page<UsuarioResponse> listar(Pageable pagina) {
        return usuarios.listar(pagina).map(UsuarioResponse::de);
    }

    public UsuarioResponse buscar(Long pessoaId) {
        return UsuarioResponse.de(obter(pessoaId));
    }

    @Transactional
    public SenhaTemporariaResponse criar(UsuarioRequest dados) {
        Pessoa pessoa = pessoas.findById(dados.pessoaId())
                .orElseThrow(() -> new NaoEncontradoException("Pessoa " + dados.pessoaId() + " não encontrada."));
        if (usuarios.existsById(pessoa.getId())) {
            throw new ConflitoException(pessoa.getNome() + " já tem login.");
        }
        String senha = Senha.temporaria();
        Usuario usuario = usuarios.save(new Usuario(pessoa, codificador.encode(senha), dados.papel()));
        return new SenhaTemporariaResponse(UsuarioResponse.de(usuario), senha);
    }

    @Transactional
    public UsuarioResponse atualizar(Long pessoaId, AtualizacaoDeUsuarioRequest dados) {
        Usuario usuario = obter(pessoaId);
        boolean deixaDeSerGestor = usuario.gestorAtivo() && (dados.papel() != Papel.GESTOR || !dados.ativo());
        // shortcut: dois gestores rebaixando um ao outro no mesmo instante passam juntos por aqui; com poucos gestores, não compensa travar a tabela
        if (deixaDeSerGestor && usuarios.countByPapelAndAtivoTrue(Papel.GESTOR) == 1) {
            throw new RegraVioladaException("O Patrimo precisa de pelo menos um gestor ativo.");
        }
        usuario.setPapel(dados.papel());
        usuario.setAtivo(dados.ativo());
        return UsuarioResponse.de(usuario);
    }

    /** Para quem esqueceu a senha: o gestor gera outra e entrega à pessoa. */
    @Transactional
    public SenhaTemporariaResponse novaSenha(Long pessoaId) {
        Usuario usuario = obter(pessoaId);
        String senha = Senha.temporaria();
        usuario.setSenhaHash(codificador.encode(senha));
        return new SenhaTemporariaResponse(UsuarioResponse.de(usuario), senha);
    }

    @Transactional
    public void trocarSenha(Long pessoaId, TrocaDeSenhaRequest dados) {
        Usuario usuario = obter(pessoaId);
        String email = usuario.getPessoa().getEmail();
        tentativas.registrar(email); // o mesmo limite do login: uma sessão esquecida aberta não serve para adivinhar a senha
        // Uma senha com mais de 72 bytes nunca foi gravada, então nem chega ao bcrypt
        if (!Senha.cabeNoBcrypt(dados.senhaAtual()) || !codificador.matches(dados.senhaAtual(), usuario.getSenhaHash())) {
            throw new RegraVioladaException("A senha atual não confere.");
        }
        tentativas.acertou(email);
        if (!Senha.cabeNoBcrypt(dados.novaSenha())) {
            throw new RegraVioladaException("A nova senha passa de " + Senha.MAXIMO_EM_BYTES
                    + " bytes, o limite do bcrypt. Cada letra com acento conta 2.");
        }
        usuario.setSenhaHash(codificador.encode(dados.novaSenha()));
    }

    /**
     * Escolha 3 do Ryan: sem nenhum gestor ativo, cria um com senha sorteada e devolve a senha para ir ao log uma vez.
     * Com um gestor já ativo, não faz nada. Serve para a primeira subida e para quem desativou todos por engano no banco.
     */
    @Transactional
    public Optional<String> criarPrimeiroGestor(String email) {
        if (usuarios.countByPapelAndAtivoTrue(Papel.GESTOR) > 0) {
            return Optional.empty();
        }
        Pessoa pessoa = pessoas.findByEmail(email).orElseGet(() -> {
            Pessoa nova = new Pessoa();
            nova.setNome("Administrador");
            nova.setEmail(email);
            return pessoas.save(nova);
        });
        String senha = Senha.temporaria();
        String hash = codificador.encode(senha);
        // Se essa pessoa já tinha login (colaborador ou desativada), ela vira o gestor com a senha nova
        Usuario usuario = usuarios.findById(pessoa.getId())
                .orElseGet(() -> usuarios.save(new Usuario(pessoa, hash, Papel.GESTOR)));
        usuario.setPapel(Papel.GESTOR);
        usuario.setAtivo(true);
        usuario.setSenhaHash(hash);
        return Optional.of(senha);
    }

    private Usuario obter(Long pessoaId) {
        return usuarios.findById(pessoaId)
                .orElseThrow(() -> new NaoEncontradoException("A pessoa " + pessoaId + " não tem login."));
    }
}
