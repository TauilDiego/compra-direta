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
 * Existe para que nenhum use case decida por {@code if}/{@code switch} de critério: validar a proposta
 * e apurar o vencedor ficam num lugar só por critério, e um critério sem implementação é recusado
 * pelo resolvedor em vez de cair num ramo esquecido. Um critério novo ainda exige o valor no enum e
 * ser liberado na validação da modalidade e no frontend. A apuração não muda; o registro de proposta
 * só não muda se o critério disputar um valor que a proposta já tem (preço ou desconto).
 */
public interface ICriterioJulgamentoStrategy {

    CriterioJulgamento getCriterioJulgamento();

    void validarProposta(Proposta proposta);

    Proposta apurarVencedor(List<Proposta> propostas);
}
