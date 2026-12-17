package io.github.ryanbragajr.patrimo.ativo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.ryanbragajr.patrimo.categoria.Categoria;
import io.github.ryanbragajr.patrimo.categoria.CategoriaRepository;
import io.github.ryanbragajr.patrimo.erro.ConflitoException;
import io.github.ryanbragajr.patrimo.erro.NaoEncontradoException;
import io.github.ryanbragajr.patrimo.erro.RegraVioladaException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

/** Regras do cadastro, sem banco: os repositórios são dublês do Mockito. */
@ExtendWith(MockitoExtension.class)
class AtivoServiceTest {

    private static final long NOTEBOOK = 1L;
    private static final long CARRO = 7L;

    @Mock
    AtivoRepository ativos;

    @Mock
    CategoriaRepository categorias;

    @InjectMocks
    AtivoService servico;

    private final Categoria notebook = new Categoria("Notebook", false);
    private final Categoria carro = new Categoria("Carro", true);

    private static AtivoRequest pedido(long categoriaId, String placa) {
        return new AtivoRequest(" Item de teste ", categoriaId, "   ", null, null, placa,
                LocalDate.of(2025, 3, 10), new BigDecimal("4500.00"), " Sala 2 ", null);
    }

    private static Ativo ativoComId(long id) {
        Ativo ativo = new Ativo();
        ReflectionTestUtils.setField(ativo, "id", id);
        return ativo;
    }

    @Test
    void criaDisponivelELimpaOsTextos() {
        when(categorias.findById(NOTEBOOK)).thenReturn(Optional.of(notebook));
        when(ativos.save(any())).thenAnswer(chamada -> chamada.getArgument(0));

        AtivoResponse criado = servico.criar(pedido(NOTEBOOK, null));

        assertThat(criado.status()).isEqualTo(StatusAtivo.DISPONIVEL);
        assertThat(criado.nome()).isEqualTo("Item de teste");
        assertThat(criado.marca()).as("só espaços vira vazio").isNull();
        assertThat(criado.localizacao()).isEqualTo("Sala 2");
        assertThat(criado.categoria().nome()).isEqualTo("Notebook");
    }

    @Test
    void recusaCategoriaQueNaoExiste() {
        when(categorias.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.criar(pedido(99L, null)))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessageContaining("99");
        verify(ativos, never()).save(any());
    }

    @Test
    void carroSemPlacaNaoPassa() {
        when(categorias.findById(CARRO)).thenReturn(Optional.of(carro));

        assertThatThrownBy(() -> servico.criar(pedido(CARRO, "  ")))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessageContaining("exige placa");
    }

    @Test
    void notebookComPlacaNaoPassa() {
        when(categorias.findById(NOTEBOOK)).thenReturn(Optional.of(notebook));

        assertThatThrownBy(() -> servico.criar(pedido(NOTEBOOK, "ABC1D23")))
                .isInstanceOf(RegraVioladaException.class)
                .hasMessageContaining("não tem placa");
    }

    @Test
    void gravaAPlacaPadronizada() {
        when(categorias.findById(CARRO)).thenReturn(Optional.of(carro));
        when(ativos.findByPlaca("ABC1D23")).thenReturn(Optional.empty());
        when(ativos.save(any())).thenAnswer(chamada -> chamada.getArgument(0));

        assertThat(servico.criar(pedido(CARRO, "abc-1d23")).placa()).isEqualTo("ABC1D23");
    }

    @Test
    void placaDeOutroAtivoDaConflito() {
        when(categorias.findById(CARRO)).thenReturn(Optional.of(carro));
        when(ativos.findByPlaca("ABC1D23")).thenReturn(Optional.of(ativoComId(42L)));

        assertThatThrownBy(() -> servico.criar(pedido(CARRO, "ABC1D23")))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("ABC1D23");
        verify(ativos, never()).save(any());
    }

    @Test
    void editarMantendoAPropriaPlacaPassa() {
        Ativo existente = ativoComId(42L);
        when(ativos.findById(42L)).thenReturn(Optional.of(existente));
        when(categorias.findById(CARRO)).thenReturn(Optional.of(carro));
        when(ativos.findByPlaca("ABC1D23")).thenReturn(Optional.of(existente));

        assertThat(servico.atualizar(42L, pedido(CARRO, "ABC1D23")).placa()).isEqualTo("ABC1D23");
    }

    @Test
    void itemComHistoricoNaoPodeSerExcluido() {
        Ativo comHistorico = ativoComId(42L);
        ReflectionTestUtils.setField(comHistorico, "codigo", "PAT-000042");
        when(ativos.findById(42L)).thenReturn(Optional.of(comHistorico));
        // É o que o banco faz quando um empréstimo ou conserto ainda aponta para o item (chave estrangeira)
        doThrow(new DataIntegrityViolationException("fk")).when(ativos).flush();

        assertThatThrownBy(() -> servico.excluir(42L))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("PAT-000042")
                .hasMessageContaining("dê baixa");
    }

    @Test
    void ativoQueNaoExisteDaNaoEncontrado() {
        when(ativos.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.buscar(99L))
                .isInstanceOf(NaoEncontradoException.class)
                .hasMessage("Ativo 99 não encontrado.");
    }
}
