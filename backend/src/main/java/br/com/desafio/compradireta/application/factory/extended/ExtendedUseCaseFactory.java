package br.com.desafio.compradireta.application.factory.extended;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApurarVencedorMaiorDescontoStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApurarVencedorMenorPrecoStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApurarVencedorNaoSeAplicaStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApurarVencedorStrategyResolver;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.IApurarVencedorStrategy;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.validarregras.IValidarRegrasCompraDiretaExtendedUseCase;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.validarregras.ValidarRegrasCompraDiretaExtendedUseCaseImpl;

@Configuration
public class ExtendedUseCaseFactory {

    @Bean
    public IValidarRegrasCompraDiretaExtendedUseCase validarRegrasCompraDiretaExtendedUseCase() {
        return ValidarRegrasCompraDiretaExtendedUseCaseImpl.builder().build();
    }

    @Bean
    public IApurarVencedorStrategy apurarVencedorMenorPrecoStrategy() {
        return ApurarVencedorMenorPrecoStrategy.builder().build();
    }

    @Bean
    public IApurarVencedorStrategy apurarVencedorMaiorDescontoStrategy() {
        return ApurarVencedorMaiorDescontoStrategy.builder().build();
    }

    @Bean
    public IApurarVencedorStrategy apurarVencedorNaoSeAplicaStrategy() {
        return ApurarVencedorNaoSeAplicaStrategy.builder().build();
    }

    /**
     * Recebe todas as estratégias registradas acima. Um critério novo é só mais um @Bean de
     * IApurarVencedorStrategy: nem o resolvedor nem o use case mudam.
     */
    @Bean
    public ApurarVencedorStrategyResolver apurarVencedorStrategyResolver(List<IApurarVencedorStrategy> estrategias) {
        return ApurarVencedorStrategyResolver.builder()
                .estrategias(estrategias)
                .build();
    }
}
