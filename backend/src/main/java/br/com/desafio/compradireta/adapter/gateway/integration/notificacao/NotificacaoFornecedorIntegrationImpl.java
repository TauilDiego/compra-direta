package br.com.desafio.compradireta.adapter.gateway.integration.notificacao;

import java.time.LocalDateTime;

import org.springframework.amqp.rabbit.core.RabbitTemplate;

import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.interfaces.integration.INotificacaoFornecedorIntegration;

public class NotificacaoFornecedorIntegrationImpl implements INotificacaoFornecedorIntegration {

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String routingKeyCompraPublicada;

    public NotificacaoFornecedorIntegrationImpl(RabbitTemplate rabbitTemplate, String exchange,
            String routingKeyCompraPublicada) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.routingKeyCompraPublicada = routingKeyCompraPublicada;
    }

    @Override
    public void notificarPublicacao(CompraDireta compraDireta) {
        rabbitTemplate.convertAndSend(exchange, routingKeyCompraPublicada,
                CompraDiretaPublicadaMessageConverter.converter(compraDireta, LocalDateTime.now()));
    }
}
