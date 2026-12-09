package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import java.math.BigDecimal;
import java.util.Comparator;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import lombok.Builder;

@Builder
public class ApurarVencedorMenorPrecoStrategy extends ApurarVencedorPorComparacaoStrategy {

    @Override
    public CriterioJulgamento getCriterioJulgamento() {
        return CriterioJulgamento.MENOR_PRECO;
    }

    @Override
    protected BigDecimal valorEmDisputa(Proposta proposta) {
        return proposta.getValorProposto();
    }

    @Override
    protected Comparator<BigDecimal> ordemDoMelhorParaOPior() {
        return Comparator.naturalOrder();
    }

    @Override
    protected String mensagemValorAusente() {
        return "Todas as propostas devem ter valor proposto para o critério MENOR_PRECO";
    }
}
