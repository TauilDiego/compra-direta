package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.exception.NegocioException;

class ApurarVencedorStrategyResolverTest {

    @Test
    void deveResolverEstrategiaDoCriterioQuandoTodasAsEstrategiasEstaoRegistradasTest() {
        ApurarVencedorStrategyResolver resolver = ApurarVencedorStrategyResolver.builder()
                .estrategias(List.of(
                        ApurarVencedorMenorPrecoStrategy.builder().build(),
                        ApurarVencedorMaiorDescontoStrategy.builder().build(),
                        ApurarVencedorNaoSeAplicaStrategy.builder().build()))
                .build();

        IApurarVencedorStrategy menorPreco = resolver.resolver(CriterioJulgamento.MENOR_PRECO);
        IApurarVencedorStrategy maiorDesconto = resolver.resolver(CriterioJulgamento.MAIOR_DESCONTO);
        IApurarVencedorStrategy naoSeAplica = resolver.resolver(CriterioJulgamento.NAO_SE_APLICA);

        assertInstanceOf(ApurarVencedorMenorPrecoStrategy.class, menorPreco);
        assertInstanceOf(ApurarVencedorMaiorDescontoStrategy.class, maiorDesconto);
        assertInstanceOf(ApurarVencedorNaoSeAplicaStrategy.class, naoSeAplica);
    }

    @Test
    void deveLancarNegocioExceptionQuandoCriterioNaoTemEstrategiaRegistradaTest() {
        ApurarVencedorStrategyResolver resolver = ApurarVencedorStrategyResolver.builder()
                .estrategias(List.of(ApurarVencedorMenorPrecoStrategy.builder().build()))
                .build();

        assertThrows(NegocioException.class, () -> resolver.resolver(CriterioJulgamento.MAIOR_DESCONTO));
    }

    @Test
    void deveLancarIllegalStateExceptionQuandoCriterioRegistradoEmDuasEstrategiasTest() {
        List<IApurarVencedorStrategy> estrategiasDuplicadas = List.of(
                ApurarVencedorMenorPrecoStrategy.builder().build(),
                ApurarVencedorMenorPrecoStrategy.builder().build());

        assertThrows(IllegalStateException.class,
                () -> ApurarVencedorStrategyResolver.builder().estrategias(estrategiasDuplicadas).build());
    }
}
