package br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento;

import java.math.BigDecimal;
import java.util.Comparator;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import lombok.Builder;

@Builder
public class CriterioMenorPrecoStrategy extends CriterioPorComparacaoStrategy {

    @Override
    public CriterioJulgamento getCriterioJulgamento() {
        return CriterioJulgamento.MENOR_PRECO;
    }

    @Override
    protected BigDecimal valorEmDisputa(Proposta proposta) {
        return proposta.getValorProposto();
    }

    @Override
    protected String nomeDoValor() {
        return "valor proposto";
    }

    @Override
    protected Comparator<BigDecimal> ordemDoMelhorParaOPior() {
        return Comparator.naturalOrder();
    }
}
