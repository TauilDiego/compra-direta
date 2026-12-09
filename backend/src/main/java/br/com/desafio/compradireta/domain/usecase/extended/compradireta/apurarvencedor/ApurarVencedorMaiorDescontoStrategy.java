package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import java.math.BigDecimal;
import java.util.Comparator;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import lombok.Builder;

@Builder
public class ApurarVencedorMaiorDescontoStrategy extends ApurarVencedorPorComparacaoStrategy {

    @Override
    public CriterioJulgamento getCriterioJulgamento() {
        return CriterioJulgamento.MAIOR_DESCONTO;
    }

    @Override
    protected BigDecimal valorEmDisputa(Proposta proposta) {
        return proposta.getPercentualDesconto();
    }

    @Override
    protected Comparator<BigDecimal> ordemDoMelhorParaOPior() {
        return Comparator.reverseOrder();
    }

    @Override
    protected String mensagemValorAusente() {
        return "Todas as propostas devem ter percentual de desconto para o critério MAIOR_DESCONTO";
    }
}
