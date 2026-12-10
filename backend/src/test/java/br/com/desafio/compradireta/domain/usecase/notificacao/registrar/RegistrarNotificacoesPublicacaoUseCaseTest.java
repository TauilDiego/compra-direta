package br.com.desafio.compradireta.domain.usecase.notificacao.registrar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.constant.StatusNotificacao;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDiretaFornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.NotificacaoFornecedor;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.INotificacaoFornecedorDataProvider;

@ExtendWith(MockitoExtension.class)
class RegistrarNotificacoesPublicacaoUseCaseTest {

    @Mock
    private ICompraDiretaDataProvider compraDiretaDataProvider;
    @Mock
    private INotificacaoFornecedorDataProvider notificacaoFornecedorDataProvider;

    private RegistrarNotificacoesPublicacaoUseCase registrarNotificacoesPublicacaoUseCase;

    @BeforeEach
    void setUp() {
        registrarNotificacoesPublicacaoUseCase = RegistrarNotificacoesPublicacaoUseCase.builder()
                .compraDiretaDataProvider(compraDiretaDataProvider)
                .notificacaoFornecedorDataProvider(notificacaoFornecedorDataProvider)
                .build();
    }

    @Test
    void deveRegistrarNotificacaoEnviadaParaCadaConvidadoQuandoNenhumFoiNotificadoTest() {
        CompraDireta compraDireta = compraDiretaPublicadaComConvidados(1L, 2L, 3L);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(any(Long.class), any(Long.class)))
                .thenReturn(false);

        RegistrarNotificacoesPublicacaoOutput output = registrarNotificacoesPublicacaoUseCase.executar(10L);

        ArgumentCaptor<NotificacaoFornecedor> captor = ArgumentCaptor.forClass(NotificacaoFornecedor.class);
        verify(notificacaoFornecedorDataProvider, times(3)).salvar(captor.capture());
        assertEquals(List.of(1L, 2L, 3L),
                captor.getAllValues().stream().map(notificacao -> notificacao.getFornecedor().getId()).toList());
        assertTrue(captor.getAllValues().stream()
                .allMatch(notificacao -> notificacao.getStatus() == StatusNotificacao.ENVIADA
                        && notificacao.getCompraDireta() == compraDireta));
        assertNotNull(captor.getValue().getDataEnvio());
        assertEquals(3, output.getNotificacoesRegistradas());
        assertEquals(0, output.getNotificacoesJaExistentes());
    }

    @Test
    void deveIgnorarFornecedorJaNotificadoQuandoMensagemEReprocessadaTest() {
        CompraDireta compraDireta = compraDiretaPublicadaComConvidados(1L, 2L, 3L);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(10L, 1L)).thenReturn(true);
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(10L, 2L)).thenReturn(true);
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(10L, 3L)).thenReturn(false);

        RegistrarNotificacoesPublicacaoOutput output = registrarNotificacoesPublicacaoUseCase.executar(10L);

        ArgumentCaptor<NotificacaoFornecedor> captor = ArgumentCaptor.forClass(NotificacaoFornecedor.class);
        verify(notificacaoFornecedorDataProvider, times(1)).salvar(captor.capture());
        assertEquals(3L, captor.getValue().getFornecedor().getId());
        assertEquals(1, output.getNotificacoesRegistradas());
        assertEquals(2, output.getNotificacoesJaExistentes());
    }

    @Test
    void deveNaoRegistrarNadaQuandoTodosOsConvidadosJaForamNotificadosTest() {
        CompraDireta compraDireta = compraDiretaPublicadaComConvidados(7L);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(10L, 7L)).thenReturn(true);

        RegistrarNotificacoesPublicacaoOutput output = registrarNotificacoesPublicacaoUseCase.executar(10L);

        verify(notificacaoFornecedorDataProvider, never()).salvar(any(NotificacaoFornecedor.class));
        assertEquals(0, output.getNotificacoesRegistradas());
        assertEquals(1, output.getNotificacoesJaExistentes());
    }

    @Test
    void deveLancarRecursoNaoEncontradoExceptionQuandoCompraNaoExisteTest() {
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> registrarNotificacoesPublicacaoUseCase.executar(10L));

        verify(notificacaoFornecedorDataProvider, never()).salvar(any(NotificacaoFornecedor.class));
    }

    @Test
    void deveIgnorarMensagemSemRegistrarNadaQuandoCompraFoiCanceladaTest() {
        CompraDireta compraDireta = compraDiretaComConvidados(StatusCompraDireta.CANCELADA, 1L, 2L, 3L);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));

        RegistrarNotificacoesPublicacaoOutput output = registrarNotificacoesPublicacaoUseCase.executar(10L);

        verify(notificacaoFornecedorDataProvider, never()).existePorCompraDiretaEFornecedor(anyLong(), anyLong());
        verify(notificacaoFornecedorDataProvider, never()).salvar(any(NotificacaoFornecedor.class));
        assertTrue(output.isIgnoradaPorStatus());
        assertEquals(StatusCompraDireta.CANCELADA, output.getStatusCompraDireta());
        assertEquals(10L, output.getCompraDiretaId());
        assertEquals(0, output.getNotificacoesRegistradas());
        assertEquals(0, output.getNotificacoesJaExistentes());
    }

    @Test
    void deveIgnorarMensagemSemRegistrarNadaQuandoCompraFoiHomologadaTest() {
        CompraDireta compraDireta = compraDiretaComConvidados(StatusCompraDireta.HOMOLOGADA, 1L, 2L, 3L);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));

        RegistrarNotificacoesPublicacaoOutput output = registrarNotificacoesPublicacaoUseCase.executar(10L);

        verify(notificacaoFornecedorDataProvider, never()).existePorCompraDiretaEFornecedor(anyLong(), anyLong());
        verify(notificacaoFornecedorDataProvider, never()).salvar(any(NotificacaoFornecedor.class));
        assertTrue(output.isIgnoradaPorStatus());
        assertEquals(StatusCompraDireta.HOMOLOGADA, output.getStatusCompraDireta());
        assertEquals(0, output.getNotificacoesRegistradas());
        assertEquals(0, output.getNotificacoesJaExistentes());
    }

    @Test
    void deveRegistrarNotificacaoParaCadaConvidadoQuandoCompraEstaEmJulgamentoTest() {
        CompraDireta compraDireta = compraDiretaComConvidados(StatusCompraDireta.EM_JULGAMENTO, 1L, 2L, 3L);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(any(Long.class), any(Long.class)))
                .thenReturn(false);

        RegistrarNotificacoesPublicacaoOutput output = registrarNotificacoesPublicacaoUseCase.executar(10L);

        verify(notificacaoFornecedorDataProvider, times(3)).salvar(any(NotificacaoFornecedor.class));
        assertFalse(output.isIgnoradaPorStatus());
        assertEquals(StatusCompraDireta.EM_JULGAMENTO, output.getStatusCompraDireta());
        assertEquals(3, output.getNotificacoesRegistradas());
        assertEquals(0, output.getNotificacoesJaExistentes());
    }

    private CompraDireta compraDiretaPublicadaComConvidados(Long... fornecedoresIds) {
        return compraDiretaComConvidados(StatusCompraDireta.PUBLICADA, fornecedoresIds);
    }

    private CompraDireta compraDiretaComConvidados(StatusCompraDireta status, Long... fornecedoresIds) {
        CompraDireta compraDireta = CompraDireta.builder()
                .id(10L)
                .numero("CD-0001/2026")
                .status(status)
                .build();
        compraDireta.setFornecedoresConvidados(Arrays.stream(fornecedoresIds)
                .map(id -> CompraDiretaFornecedor.builder()
                        .compraDireta(compraDireta)
                        .fornecedor(Fornecedor.builder().id(id).build())
                        .build())
                .toList());
        return compraDireta;
    }
}
