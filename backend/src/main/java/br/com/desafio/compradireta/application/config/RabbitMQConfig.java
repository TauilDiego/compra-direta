package br.com.desafio.compradireta.application.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Topologia (mensageria.md, MSG-03 e MSG-06):
 * <pre>
 * compra-direta.eventos (topic) --compra-direta.publicada--> compra-direta.publicada.notificar-fornecedores
 *        (falha após o retry: dead-letter) --> compra-direta.eventos.dlx (direct) --> ...notificar-fornecedores.dlq
 * </pre>
 */
@Configuration
@EnableConfigurationProperties(MensageriaProperties.class)
public class RabbitMQConfig {

    @Bean
    public TopicExchange compraDiretaEventosExchange(MensageriaProperties properties) {
        return new TopicExchange(properties.exchange(), true, false);
    }

    @Bean
    public DirectExchange compraDiretaEventosDlxExchange(MensageriaProperties properties) {
        return new DirectExchange(properties.exchangeDlx(), true, false);
    }

    @Bean
    public Queue filaNotificacaoFornecedores(MensageriaProperties properties) {
        return QueueBuilder.durable(properties.filaNotificacao())
                .deadLetterExchange(properties.exchangeDlx())
                .deadLetterRoutingKey(properties.filaNotificacaoDlq())
                .build();
    }

    @Bean
    public Queue filaNotificacaoFornecedoresDlq(MensageriaProperties properties) {
        return QueueBuilder.durable(properties.filaNotificacaoDlq()).build();
    }

    @Bean
    public Binding bindingFilaNotificacaoFornecedores(MensageriaProperties properties) {
        return BindingBuilder.bind(filaNotificacaoFornecedores(properties))
                .to(compraDiretaEventosExchange(properties))
                .with(properties.routingKeyCompraPublicada());
    }

    @Bean
    public Binding bindingFilaNotificacaoFornecedoresDlq(MensageriaProperties properties) {
        return BindingBuilder.bind(filaNotificacaoFornecedoresDlq(properties))
                .to(compraDiretaEventosDlxExchange(properties))
                .with(properties.filaNotificacaoDlq());
    }

    /** Usado pelo Spring Boot no RabbitTemplate e no container dos listeners. */
    @Bean
    public MessageConverter jackson2JsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
