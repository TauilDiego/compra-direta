package br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.exception.NegocioException;

class CriterioJulgamentoStrategyResolverTest {

    @Test
    void deveResolverEstrategiaDoCriterioQuandoTodasAsEstrategiasEstaoRegistradasTest() {
        CriterioJulgamentoStrategyResolver resolver = CriterioJulgamentoStrategyResolver.builder()
                .estrategias(List.of(
                        CriterioMenorPrecoStrategy.builder().build(),
                        CriterioMaiorDescontoStrategy.builder().build(),
                        CriterioNaoSeAplicaStrategy.builder().build()))
                .build();

        ICriterioJulgamentoStrategy menorPreco = resolver.resolver(CriterioJulgamento.MENOR_PRECO);
        ICriterioJulgamentoStrategy maiorDesconto = resolver.resolver(CriterioJulgamento.MAIOR_DESCONTO);
        ICriterioJulgamentoStrategy naoSeAplica = resolver.resolver(CriterioJulgamento.NAO_SE_APLICA);

        assertInstanceOf(CriterioMenorPrecoStrategy.class, menorPreco);
        assertInstanceOf(CriterioMaiorDescontoStrategy.class, maiorDesconto);
        assertInstanceOf(CriterioNaoSeAplicaStrategy.class, naoSeAplica);
    }

    @Test
    void deveLancarNegocioExceptionQuandoCriterioNaoTemEstrategiaRegistradaTest() {
        CriterioJulgamentoStrategyResolver resolver = CriterioJulgamentoStrategyResolver.builder()
                .estrategias(List.of(CriterioMenorPrecoStrategy.builder().build()))
                .build();

        assertThrows(NegocioException.class, () -> resolver.resolver(CriterioJulgamento.MAIOR_DESCONTO));
    }

    @Test
    void deveLancarIllegalStateExceptionQuandoCriterioRegistradoEmDuasEstrategiasTest() {
        List<ICriterioJulgamentoStrategy> estrategiasDuplicadas = List.of(
                CriterioMenorPrecoStrategy.builder().build(),
                CriterioMenorPrecoStrategy.builder().build());

        assertThrows(IllegalStateException.class,
                () -> CriterioJulgamentoStrategyResolver.builder().estrategias(estrategiasDuplicadas).build());
    }
}
