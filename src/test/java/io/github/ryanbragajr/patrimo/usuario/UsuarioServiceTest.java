package io.github.ryanbragajr.patrimo.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import io.github.ryanbragajr.patrimo.pessoa.Pessoa;
import io.github.ryanbragajr.patrimo.pessoa.PessoaRepository;
import java.time.Clock;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    UsuarioRepository usuarios;

    @Mock
    PessoaRepository pessoas;

    // O codificador de verdade: o teste confere o bcrypt, não um dublê dele
    private final PasswordEncoder codificador = PasswordEncoderFactories.createDelegatingPasswordEncoder();

    private UsuarioService servico;

    @BeforeEach
    void montar() {
        servico = new UsuarioService(usuarios, pessoas, codificador, new Tentativas(Clock.systemUTC()));
    }

    private static Pessoa pessoa(long id, String nome, String email) {
        Pessoa pessoa = new Pessoa();
        ReflectionTestUtils.setField(pessoa, "id", id);
        pessoa.setNome(nome);
        pessoa.setEmail(email);
        return pessoa;
    }

    private Usuario usuario(Pessoa pessoa, String senha, Papel papel) {
        Usuario usuario = new Usuario(pessoa, codificador.encode(senha), papel);
        ReflectionTestUtils.setField(usuario, "pessoaId", pessoa.getId());
        return usuario;
    }

    @Test
    void aSenhaTemporariaSaiSoNaRespostaEOBancoGuardaOHash() {
        when(pessoas.findById(5L)).thenReturn(Optional.of(pessoa(5L, "Ana Souza", "ana@empresa.com")));
        when(usuarios.save(any())).thenAnswer(chamada -> chamada.getArgument(0));

        SenhaTemporariaResponse criado = servico.criar(new UsuarioRequest(5L, Papel.COLABORADOR));

        ArgumentCaptor<Usuario> gravado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(gravado.capture());
        assertThat(criado.senhaTemporaria()).matches("[A-Za-z0-9_-]{20}");
        assertThat(gravado.getValue().getSenhaHash()).startsWith("{bcrypt}$2a$").doesNotContain(criado.senhaTemporaria());
        assertThat(codificador.matches(criado.senhaTemporaria(), gravado.getValue().getSenhaHash())).isTrue();
        assertThat(criado.usuario().papel()).isEqualTo(Papel.COLABORADOR);
        assertThat(criado.usuario().ativo()).isTrue();
    }

    @Test
    void aSenhaTemporariaEhSorteadaACadaVez() {
        assertThat(Senha.temporaria()).isNotEqualTo(Senha.temporaria());
    }

    @Test
    void quemJaTemLoginNaoGanhaOutro() {
        when(pessoas.findById(5L)).thenReturn(Optional.of(pessoa(5L, "Ana Souza", "ana@empresa.com")));
        when(usuarios.existsById(5L)).thenReturn(true);

        assertThatThrownBy(() -> servico.criar(new UsuarioRequest(5L, Papel.GESTOR)))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Ana Souza já tem login.");
        verify(usuarios, never()).save(any());
    }

    @Test
    void loginParaPessoaQueNaoExisteDa404() {
        assertThatThrownBy(() -> servico.criar(new UsuarioRequest(99L, Papel.COLABORADOR)))
                .isInstanceOf(NaoEncontradoException.class)
                .hasMessage("Pessoa 99 não encontrada.");
    }

    @Test
    void oUltimoGestorAtivoNaoSai() {
        Usuario unico = usuario(pessoa(1L, "Gil Gestor", "gil@empresa.com"), "senha do gil gestor", Papel.GESTOR);
        when(usuarios.findById(1L)).thenReturn(Optional.of(unico));
        when(usuarios.countByPapelAndAtivoTrue(Papel.GESTOR)).thenReturn(1L);

        assertThatThrownBy(() -> servico.atualizar(1L, new AtualizacaoDeUsuarioRequest(Papel.COLABORADOR, true)))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessage("O Patrimo precisa de pelo menos um gestor ativo.");
        assertThatThrownBy(() -> servico.atualizar(1L, new AtualizacaoDeUsuarioRequest(Papel.GESTOR, false)))
                .isInstanceOf(RegraVioladaException.class);
        assertThat(unico.gestorAtivo()).isTrue();
    }

    @Test
    void comOutroGestorAtivoDaParaRebaixar() {
        Usuario gil = usuario(pessoa(1L, "Gil Gestor", "gil@empresa.com"), "senha do gil gestor", Papel.GESTOR);
        when(usuarios.findById(1L)).thenReturn(Optional.of(gil));
        when(usuarios.countByPapelAndAtivoTrue(Papel.GESTOR)).thenReturn(2L);

        UsuarioResponse rebaixado = servico.atualizar(1L, new AtualizacaoDeUsuarioRequest(Papel.COLABORADOR, true));

        assertThat(rebaixado.papel()).isEqualTo(Papel.COLABORADOR);
    }

    @Test
    void desativarUmColaboradorNaoOlhaOsGestores() {
        Usuario ana = usuario(pessoa(5L, "Ana Souza", "ana@empresa.com"), "senha da ana souza", Papel.COLABORADOR);
        when(usuarios.findById(5L)).thenReturn(Optional.of(ana));

        assertThat(servico.atualizar(5L, new AtualizacaoDeUsuarioRequest(Papel.COLABORADOR, false)).ativo()).isFalse();
        verify(usuarios, never()).countByPapelAndAtivoTrue(any());
    }

    @Test
    void trocarASenha() {
        Usuario ana = usuario(pessoa(5L, "Ana Souza", "ana@empresa.com"), "senha temporaria da ana", Papel.COLABORADOR);
        when(usuarios.findById(5L)).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> servico.trocarSenha(5L, new TrocaDeSenhaRequest("outra senha qualquer", "cafe com pao de queijo")))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessage("A senha atual não confere.");
        // 40 letras, mas 80 bytes: o ç ocupa 2 bytes em UTF-8, e o bcrypt ignoraria o que passa de 72
        assertThatThrownBy(() -> servico.trocarSenha(5L, new TrocaDeSenhaRequest("senha temporaria da ana", "ç".repeat(40))))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessage("A nova senha passa de 72 bytes, o limite do bcrypt. Cada letra com acento conta 2.");

        servico.trocarSenha(5L, new TrocaDeSenhaRequest("senha temporaria da ana", "cafe com pao de queijo"));

        assertThat(codificador.matches("cafe com pao de queijo", ana.getSenhaHash())).isTrue();
    }

    @Test
    void senhaAtualGiganteNaoChegaAoBcrypt() {
        Usuario ana = usuario(pessoa(5L, "Ana Souza", "ana@empresa.com"), "senha temporaria da ana", Papel.COLABORADOR);
        when(usuarios.findById(5L)).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> servico.trocarSenha(5L, new TrocaDeSenhaRequest("a".repeat(100), "cafe com pao de queijo")))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessage("A senha atual não confere.");
    }

    @Test
    void oGestorGeraOutraSenhaParaQuemEsqueceu() {
        Usuario ana = usuario(pessoa(5L, "Ana Souza", "ana@empresa.com"), "senha esquecida da ana", Papel.COLABORADOR);
        when(usuarios.findById(5L)).thenReturn(Optional.of(ana));

        String nova = servico.novaSenha(5L).senhaTemporaria();

        assertThat(codificador.matches(nova, ana.getSenhaHash())).isTrue();
        assertThat(codificador.matches("senha esquecida da ana", ana.getSenhaHash())).isFalse();
    }

    @Test
    void comUmGestorAtivoOPrimeiroGestorNaoFazNada() { // escolha 3 do Ryan
        when(usuarios.countByPapelAndAtivoTrue(Papel.GESTOR)).thenReturn(1L);

        assertThat(servico.criarPrimeiroGestor("admin@patrimo.local")).isEmpty();
        verify(pessoas, never()).save(any());
        verify(usuarios, never()).save(any());
    }

    @Test
    void numaInstalacaoNovaNasceOAdministrador() {
        when(pessoas.findByEmail("admin@patrimo.local")).thenReturn(Optional.empty());
        when(pessoas.save(any())).thenAnswer(chamada -> {
            Pessoa nova = chamada.getArgument(0);
            ReflectionTestUtils.setField(nova, "id", 1L);
            return nova;
        });
        when(usuarios.save(any())).thenAnswer(chamada -> chamada.getArgument(0));

        String senha = servico.criarPrimeiroGestor("admin@patrimo.local").orElseThrow();

        ArgumentCaptor<Usuario> gravado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(gravado.capture());
        assertThat(gravado.getValue().getPessoa().getNome()).isEqualTo("Administrador");
        assertThat(gravado.getValue().gestorAtivo()).isTrue();
        assertThat(codificador.matches(senha, gravado.getValue().getSenhaHash())).isTrue();
    }

    @Test
    void seOAdminJaEraColaboradorDesativadoEleVoltaComoGestor() {
        Pessoa admin = pessoa(1L, "Administrador", "admin@patrimo.local");
        Usuario antigo = usuario(admin, "senha antiga do admin", Papel.COLABORADOR);
        antigo.setAtivo(false);
        when(pessoas.findByEmail("admin@patrimo.local")).thenReturn(Optional.of(admin));
        when(usuarios.findById(1L)).thenReturn(Optional.of(antigo));

        String senha = servico.criarPrimeiroGestor("admin@patrimo.local").orElseThrow();

        assertThat(antigo.gestorAtivo()).isTrue();
        assertThat(codificador.matches(senha, antigo.getSenhaHash())).isTrue();
    }
}
