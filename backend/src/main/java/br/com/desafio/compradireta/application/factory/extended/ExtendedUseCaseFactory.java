package br.com.desafio.compradireta.application.factory.extended;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento.CriterioJulgamentoStrategyResolver;
import br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento.CriterioMaiorDescontoStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento.CriterioMenorPrecoStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento.CriterioNaoSeAplicaStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento.ICriterioJulgamentoStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.validarregras.IValidarRegrasCompraDiretaExtendedUseCase;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.validarregras.ValidarRegrasCompraDiretaExtendedUseCaseImpl;

@Configuration
public class ExtendedUseCaseFactory {

    @Bean
    public IValidarRegrasCompraDiretaExtendedUseCase validarRegrasCompraDiretaExtendedUseCase() {
        return ValidarRegrasCompraDiretaExtendedUseCaseImpl.builder().build();
    }

    @Bean
    public ICriterioJulgamentoStrategy criterioMenorPrecoStrategy() {
        return CriterioMenorPrecoStrategy.builder().build();
    }

    @Bean
    public ICriterioJulgamentoStrategy criterioMaiorDescontoStrategy() {
        return CriterioMaiorDescontoStrategy.builder().build();
    }

    @Bean
    public ICriterioJulgamentoStrategy criterioNaoSeAplicaStrategy() {
        return CriterioNaoSeAplicaStrategy.builder().build();
    }

    /**
     * Recebe todas as estratégias registradas acima. Um critério novo é só mais um @Bean de
     * ICriterioJulgamentoStrategy: nem o resolvedor nem os use cases
     * (registro de proposta e apuração do vencedor) mudam.
     */
    @Bean
    public CriterioJulgamentoStrategyResolver criterioJulgamentoStrategyResolver(List<ICriterioJulgamentoStrategy> estrategias) {
        return CriterioJulgamentoStrategyResolver.builder()
                .estrategias(estrategias)
                .build();
    }
}
