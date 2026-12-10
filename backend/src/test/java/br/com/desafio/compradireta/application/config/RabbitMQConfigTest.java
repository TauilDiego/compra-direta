package br.com.desafio.compradireta.application.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;

class RabbitMQConfigTest {

    private final MensageriaProperties properties = new MensageriaProperties("compra-direta.eventos",
            "compra-direta.publicada", "compra-direta.publicada.notificar-fornecedores", "compra-direta.eventos.dlx",
            "compra-direta.publicada.notificar-fornecedores.dlq");

    private RabbitMQConfig rabbitMQConfig;

    @BeforeEach
    void setUp() {
        rabbitMQConfig = new RabbitMQConfig();
    }

    @Test
    void deveDeclararFilaDuravelComDeadLetterParaADlqQuandoTopologiaEMontadaTest() {
        Queue fila = rabbitMQConfig.filaNotificacaoFornecedores(properties);

        assertTrue(fila.isDurable());
        assertEquals("compra-direta.eventos.dlx", fila.getArguments().get("x-dead-letter-exchange"));
        assertEquals("compra-direta.publicada.notificar-fornecedores.dlq",
                fila.getArguments().get("x-dead-letter-routing-key"));
    }

    @Test
    void deveLigarDlqNaExchangeDlxPeloNomeDaDlqQuandoTopologiaEMontadaTest() {
        Binding binding = rabbitMQConfig.bindingFilaNotificacaoFornecedoresDlq(properties);

        assertEquals("compra-direta.publicada.notificar-fornecedores.dlq", binding.getDestination());
        assertEquals("compra-direta.eventos.dlx", binding.getExchange());
        assertEquals("compra-direta.publicada.notificar-fornecedores.dlq", binding.getRoutingKey());
    }
}
