package br.com.desafio.compradireta.application.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Nomes da topologia RabbitMQ, lidos do bloco compra-direta.mensageria do application.yml
 * (mensageria.md, MSG-04 e MSG-05).
 */
@ConfigurationProperties(prefix = "compra-direta.mensageria")
public record MensageriaProperties(
        String exchange,
        String routingKeyCompraPublicada,
        String filaNotificacao,
        String exchangeDlx,
        String filaNotificacaoDlq) {
}
