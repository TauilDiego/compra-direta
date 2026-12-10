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
     * Recebe todas as estratégias registradas acima. A estratégia de um critério novo é mais um @Bean
     * de ICriterioJulgamentoStrategy, e nem o resolvedor nem a apuração do vencedor mudam. O critério
     * em si ainda precisa do valor no enum e de ser liberado em
     * ValidarRegrasCompraDiretaExtendedUseCaseImpl e no frontend; se disputar um valor que a proposta
     * não tem (só há preço e desconto), a proposta também precisa ganhar esse campo.
     */
    @Bean
    public CriterioJulgamentoStrategyResolver criterioJulgamentoStrategyResolver(List<ICriterioJulgamentoStrategy> estrategias) {
        return CriterioJulgamentoStrategyResolver.builder()
                .estrategias(estrategias)
                .build();
    }
}
