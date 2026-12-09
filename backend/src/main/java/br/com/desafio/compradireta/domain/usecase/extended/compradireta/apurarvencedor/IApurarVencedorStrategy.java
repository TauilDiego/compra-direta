package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import java.util.List;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;

/**
 * Estratégia de apuração do vencedor de uma compra direta, uma por critério de julgamento.
 * <p>
 * O contrato é "dadas as propostas recebidas, devolva a vencedora ou lance NegocioException". Ele
 * acomoda tanto os critérios que comparam propostas (menor preço, maior desconto) quanto os que
 * só validam uma condição (inexigibilidade: proposta única da fonte exclusiva).
 */
public interface IApurarVencedorStrategy {

    CriterioJulgamento getCriterioJulgamento();

    Proposta apurar(List<Proposta> propostas);
}
