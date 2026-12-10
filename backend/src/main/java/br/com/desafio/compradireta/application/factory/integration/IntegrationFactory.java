package br.com.desafio.compradireta.application.factory.integration;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.desafio.compradireta.adapter.gateway.integration.notificacao.NotificacaoFornecedorIntegrationImpl;
import br.com.desafio.compradireta.application.config.MensageriaProperties;
import br.com.desafio.compradireta.domain.interfaces.integration.INotificacaoFornecedorIntegration;

@Configuration
public class IntegrationFactory {

    @Bean
    public INotificacaoFornecedorIntegration notificacaoFornecedorIntegration(RabbitTemplate rabbitTemplate,
            MensageriaProperties mensageriaProperties) {
        return new NotificacaoFornecedorIntegrationImpl(rabbitTemplate, mensageriaProperties.exchange(),
                mensageriaProperties.routingKeyCompraPublicada());
    }
}
