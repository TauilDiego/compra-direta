package br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento;

import java.math.BigDecimal;
import java.util.Comparator;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import lombok.Builder;

@Builder
public class CriterioMaiorDescontoStrategy extends CriterioPorComparacaoStrategy {

    @Override
    public CriterioJulgamento getCriterioJulgamento() {
        return CriterioJulgamento.MAIOR_DESCONTO;
    }

    @Override
    protected BigDecimal valorEmDisputa(Proposta proposta) {
        return proposta.getPercentualDesconto();
    }

    @Override
    protected String nomeDoValor() {
        return "percentual de desconto";
    }

    @Override
    protected Comparator<BigDecimal> ordemDoMelhorParaOPior() {
        return Comparator.reverseOrder();
    }
}
