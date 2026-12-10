package br.com.desafio.compradireta.adapter.entrypoint.consumer.compradireta;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.desafio.compradireta.adapter.gateway.integration.notificacao.CompraDiretaPublicadaMessage;
import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.usecase.notificacao.registrar.RegistrarNotificacoesPublicacaoOutput;
import br.com.desafio.compradireta.domain.usecase.notificacao.registrar.RegistrarNotificacoesPublicacaoUseCase;

@ExtendWith(MockitoExtension.class)
class CompraDiretaPublicadaConsumerTest {

    @Mock
    private RegistrarNotificacoesPublicacaoUseCase registrarNotificacoesPublicacaoUseCase;

    private CompraDiretaPublicadaConsumer compraDiretaPublicadaConsumer;

    @BeforeEach
    void setUp() {
        compraDiretaPublicadaConsumer = new CompraDiretaPublicadaConsumer(registrarNotificacoesPublicacaoUseCase);
    }

    @Test
    void deveRegistrarNotificacoesDaCompraQuandoMensagemChegaTest() {
        when(registrarNotificacoesPublicacaoUseCase.executar(10L))
                .thenReturn(RegistrarNotificacoesPublicacaoOutput.builder()
                        .compraDiretaId(10L)
                        .notificacoesRegistradas(3)
                        .notificacoesJaExistentes(0)
                        .statusCompraDireta(StatusCompraDireta.PUBLICADA)
                        .build());

        compraDiretaPublicadaConsumer.receber(mensagem(10L));

        verify(registrarNotificacoesPublicacaoUseCase).executar(10L);
    }

    @Test
    void deveConfirmarMensagemSemExcecaoQuandoUseCaseIgnoraPorStatusTest() {
        when(registrarNotificacoesPublicacaoUseCase.executar(10L))
                .thenReturn(RegistrarNotificacoesPublicacaoOutput.builder()
                        .compraDiretaId(10L)
                        .ignoradaPorStatus(true)
                        .statusCompraDireta(StatusCompraDireta.CANCELADA)
                        .build());

        assertDoesNotThrow(() -> compraDiretaPublicadaConsumer.receber(mensagem(10L)));

        verify(registrarNotificacoesPublicacaoUseCase).executar(10L);
    }

    @Test
    void devePropagarExcecaoQuandoUseCaseFalhaParaContainerRetentarEEnviarADlqTest() {
        when(registrarNotificacoesPublicacaoUseCase.executar(99L))
                .thenThrow(new RecursoNaoEncontradoException("Compra direta não encontrada"));

        assertThrows(RecursoNaoEncontradoException.class, () -> compraDiretaPublicadaConsumer.receber(mensagem(99L)));
    }

    private CompraDiretaPublicadaMessage mensagem(Long compraDiretaId) {
        return new CompraDiretaPublicadaMessage(compraDiretaId, "CD-0001/2026", LocalDateTime.of(2026, 12, 1, 10, 0));
    }
}
