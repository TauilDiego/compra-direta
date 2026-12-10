package br.com.desafio.compradireta.adapter.gateway.integration.notificacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;

@ExtendWith(MockitoExtension.class)
class NotificacaoFornecedorIntegrationImplTest {

    private static final String EXCHANGE = "compra-direta.eventos";
    private static final String ROUTING_KEY = "compra-direta.publicada";

    @Mock
    private RabbitTemplate rabbitTemplate;

    private NotificacaoFornecedorIntegrationImpl notificacaoFornecedorIntegration;

    @BeforeEach
    void setUp() {
        notificacaoFornecedorIntegration = new NotificacaoFornecedorIntegrationImpl(rabbitTemplate, EXCHANGE, ROUTING_KEY);
    }

    @Test
    void devePublicarMensagemNaExchangeDeEventosQuandoCompraEPublicadaTest() {
        CompraDireta compraDireta = CompraDireta.builder().id(10L).numero("CD-0001/2026").build();

        notificacaoFornecedorIntegration.notificarPublicacao(compraDireta);

        ArgumentCaptor<CompraDiretaPublicadaMessage> captor = ArgumentCaptor.forClass(CompraDiretaPublicadaMessage.class);
        verify(rabbitTemplate).convertAndSend(eq(EXCHANGE), eq(ROUTING_KEY), captor.capture());
        assertEquals(10L, captor.getValue().getCompraDiretaId());
        assertEquals("CD-0001/2026", captor.getValue().getNumero());
        assertNotNull(captor.getValue().getDataPublicacao());
    }
}
