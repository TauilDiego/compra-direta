package br.com.desafio.compradireta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.junit.BrokerRunningSupport;
import org.springframework.amqp.rabbit.junit.RabbitAvailable;
import org.springframework.amqp.rabbit.junit.RabbitAvailableCondition;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import br.com.desafio.compradireta.adapter.entrypoint.consumer.compradireta.CompraDiretaPublicadaConsumer;
import br.com.desafio.compradireta.adapter.gateway.integration.notificacao.CompraDiretaPublicadaMessage;
import br.com.desafio.compradireta.application.config.RabbitMQConfig;
import br.com.desafio.compradireta.application.factory.integration.IntegrationFactory;
import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDiretaFornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.NotificacaoFornecedor;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.INotificacaoFornecedorDataProvider;
import br.com.desafio.compradireta.domain.interfaces.integration.INotificacaoFornecedorIntegration;
import br.com.desafio.compradireta.domain.usecase.notificacao.registrar.RegistrarNotificacoesPublicacaoUseCase;

/**
 * Passa a mensagem pelo RabbitMQ de verdade: produtor, topologia, JSON, consumidor, retry e DLQ
 * (exceção à TST-02, em testes.md). O retry vem do application.yml e a topologia do RabbitMQConfig.
 * Só os data providers são simulados. Sem broker em localhost:5672, a classe é pulada.
 */
@RabbitAvailable
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, classes = {
        RabbitMQConfig.class,
        IntegrationFactory.class,
        CompraDiretaPublicadaConsumer.class,
        FilaNotificacaoIntegracaoTest.UseCaseConfig.class})
@ImportAutoConfiguration({RabbitAutoConfiguration.class, JacksonAutoConfiguration.class})
@DirtiesContext
class FilaNotificacaoIntegracaoTest {

    /** Nomes só desta execução: o backend pode estar no ar consumindo as filas de verdade. */
    private static final String PREFIXO = "teste-integracao." + UUID.randomUUID();
    private static final String EXCHANGE = PREFIXO + ".eventos";
    private static final String EXCHANGE_DLX = EXCHANGE + ".dlx";
    private static final String FILA = PREFIXO + ".notificar-fornecedores";
    private static final String FILA_DLQ = FILA + ".dlq";

    private static final long PRAZO_MS = 10_000;

    private static RabbitListenerEndpointRegistry listeners;

    @MockBean
    private ICompraDiretaDataProvider compraDiretaDataProvider;
    @MockBean
    private INotificacaoFornecedorDataProvider notificacaoFornecedorDataProvider;

    @Autowired
    private INotificacaoFornecedorIntegration notificacaoFornecedorIntegration;
    @Autowired
    private RabbitTemplate rabbitTemplate;

    /** Faz o papel da tabela notificacao_fornecedor. Escrita pela thread do consumidor. */
    private final List<NotificacaoFornecedor> notificacoesSalvas = new CopyOnWriteArrayList<>();

    @DynamicPropertySource
    static void usarNomesExclusivos(DynamicPropertyRegistry registry) {
        registry.add("compra-direta.mensageria.exchange", () -> EXCHANGE);
        registry.add("compra-direta.mensageria.exchange-dlx", () -> EXCHANGE_DLX);
        registry.add("compra-direta.mensageria.fila-notificacao", () -> FILA);
        registry.add("compra-direta.mensageria.fila-notificacao-dlq", () -> FILA_DLQ);
        // O vhost em que o @RabbitAvailable e a limpeza do @AfterAll conectam.
        registry.add("spring.rabbitmq.virtual-host", () -> "/");
    }

    /**
     * Conexão própria, e não a do contexto: limpa também quando o contexto falha ao subir. O
     * consumidor para antes porque, no ar, ele redeclararia a fila apagada.
     */
    @AfterAll
    static void apagarFilasEExchanges() {
        if (listeners != null) {
            listeners.stop();
        }
        BrokerRunningSupport broker = RabbitAvailableCondition.getBrokerRunning();
        broker.deleteQueues(FILA, FILA_DLQ);
        broker.deleteExchanges(EXCHANGE, EXCHANGE_DLX);
    }

    @Autowired
    void guardarListeners(RabbitListenerEndpointRegistry registry) {
        listeners = registry;
    }

    @BeforeEach
    void setUp() {
        when(notificacaoFornecedorDataProvider.salvar(any(NotificacaoFornecedor.class))).thenAnswer(invocation -> {
            notificacoesSalvas.add(invocation.getArgument(0));
            return invocation.getArgument(0);
        });
        when(notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(anyLong(), anyLong()))
                .thenAnswer(invocation -> fornecedoresNotificados(invocation.getArgument(0))
                        .contains(invocation.<Long>getArgument(1)));
    }

    @Test
    void deveNotificarCadaConvidadoQuandoPublicacaoPassaPelaFilaTest() {
        CompraDireta compraDireta = compraDiretaPublicadaComConvidados(10L, 1L, 2L, 3L);

        notificacaoFornecedorIntegration.notificarPublicacao(compraDireta);

        ArgumentCaptor<NotificacaoFornecedor> captor = ArgumentCaptor.forClass(NotificacaoFornecedor.class);
        verify(notificacaoFornecedorDataProvider, timeout(PRAZO_MS).times(3)).salvar(captor.capture());
        assertEquals(List.of(1L, 2L, 3L),
                captor.getAllValues().stream().map(notificacao -> notificacao.getFornecedor().getId()).toList());
    }

    @Test
    void deveManterUmaNotificacaoPorConvidadoQuandoMesmaPublicacaoChegaDuasVezesTest() {
        CompraDireta compraDireta = compraDiretaPublicadaComConvidados(20L, 1L, 2L, 3L);
        CompraDireta compraSeguinte = compraDiretaPublicadaComConvidados(21L, 9L);

        notificacaoFornecedorIntegration.notificarPublicacao(compraDireta);
        notificacaoFornecedorIntegration.notificarPublicacao(compraDireta);
        notificacaoFornecedorIntegration.notificarPublicacao(compraSeguinte);

        // Fila em ordem e um consumidor só: quando a compra seguinte é notificada, as duas
        // mensagens da primeira já terminaram de ser consumidas.
        verify(notificacaoFornecedorDataProvider, timeout(PRAZO_MS))
                .salvar(argThat(notificacao -> notificacao.getCompraDireta() == compraSeguinte));
        verify(compraDiretaDataProvider, times(2)).buscarPorId(20L);
        assertEquals(List.of(1L, 2L, 3L), fornecedoresNotificados(20L));
    }

    @Test
    void deveMandarMensagemOriginalParaADlqQuandoConsumidorFalhaNasTresTentativasTest() {
        CompraDireta compraInexistente = CompraDireta.builder().id(30L).numero("CD-0030/2026").build();
        LocalDateTime antesDePublicar = LocalDateTime.now();

        notificacaoFornecedorIntegration.notificarPublicacao(compraInexistente);

        LocalDateTime depoisDePublicar = LocalDateTime.now();
        Message mensagemMorta = rabbitTemplate.receive(FILA_DLQ, PRAZO_MS);
        assertNotNull(mensagemMorta, "nenhuma mensagem chegou à DLQ no prazo");
        verify(compraDiretaDataProvider, times(3)).buscarPorId(30L);
        CompraDiretaPublicadaMessage conteudo =
                (CompraDiretaPublicadaMessage) rabbitTemplate.getMessageConverter().fromMessage(mensagemMorta);
        assertEquals(30L, conteudo.getCompraDiretaId());
        assertEquals("CD-0030/2026", conteudo.getNumero());
        assertFalse(conteudo.getDataPublicacao().isBefore(antesDePublicar));
        assertFalse(conteudo.getDataPublicacao().isAfter(depoisDePublicar));
    }

    private List<Long> fornecedoresNotificados(Long compraDiretaId) {
        return notificacoesSalvas.stream()
                .filter(notificacao -> notificacao.getCompraDireta().getId().equals(compraDiretaId))
                .map(notificacao -> notificacao.getFornecedor().getId())
                .toList();
    }

    private CompraDireta compraDiretaPublicadaComConvidados(Long id, Long... fornecedoresIds) {
        CompraDireta compraDireta = CompraDireta.builder()
                .id(id)
                .numero("CD-00" + id + "/2026")
                .status(StatusCompraDireta.PUBLICADA)
                .build();
        compraDireta.setFornecedoresConvidados(Arrays.stream(fornecedoresIds)
                .map(fornecedorId -> CompraDiretaFornecedor.builder()
                        .compraDireta(compraDireta)
                        .fornecedor(Fornecedor.builder().id(fornecedorId).build())
                        .build())
                .toList());
        when(compraDiretaDataProvider.buscarPorId(id)).thenReturn(Optional.of(compraDireta));
        return compraDireta;
    }

    @TestConfiguration
    static class UseCaseConfig {

        @Bean
        RegistrarNotificacoesPublicacaoUseCase registrarNotificacoesPublicacaoUseCase(
                ICompraDiretaDataProvider compraDiretaDataProvider,
                INotificacaoFornecedorDataProvider notificacaoFornecedorDataProvider) {
            return RegistrarNotificacoesPublicacaoUseCase.builder()
                    .compraDiretaDataProvider(compraDiretaDataProvider)
                    .notificacaoFornecedorDataProvider(notificacaoFornecedorDataProvider)
                    .build();
        }
    }
}
