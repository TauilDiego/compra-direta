package br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento;

import java.util.List;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;

/**
 * Tudo o que muda conforme o critério de julgamento de uma compra direta, numa classe por critério:
 * o que uma proposta precisa trazer para ser aceita e como o vencedor é apurado.
 * <p>
 * Os dois métodos lançam NegocioException quando a regra do critério não é atendida. O contrato de
 * apuração ("dadas as propostas, devolva a vencedora") acomoda tanto os critérios que comparam
 * propostas (menor preço, maior desconto) quanto os que só validam uma condição (inexigibilidade:
 * proposta única da fonte exclusiva).
 * <p>
 * Existe para que nenhum use case decida por {@code if}/{@code switch} de critério: um critério novo
 * é uma implementação nova registrada na factory, e um critério sem implementação é recusado pelo
 * resolvedor, em vez de passar sem validação.
 */
public interface ICriterioJulgamentoStrategy {

    CriterioJulgamento getCriterioJulgamento();

    void validarProposta(Proposta proposta);

    Proposta apurarVencedor(List<Proposta> propostas);
}
