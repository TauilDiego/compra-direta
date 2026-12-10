package br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento;

import java.util.List;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

/**
 * Inexigibilidade: não há disputa. A proposta não precisa de valor nem de desconto, e a única
 * proposta, da fonte exclusiva, é a vencedora.
 */
@Builder
public class CriterioNaoSeAplicaStrategy implements ICriterioJulgamentoStrategy {

    private static final int PROPOSTAS_INEXIGIBILIDADE = 1;

    @Override
    public CriterioJulgamento getCriterioJulgamento() {
        return CriterioJulgamento.NAO_SE_APLICA;
    }

    @Override
    public void validarProposta(Proposta proposta) {
        // sem disputa, não há valor a exigir
    }

    @Override
    public Proposta apurarVencedor(List<Proposta> propostas) {
        Validator.isTrue(propostas.size() == PROPOSTAS_INEXIGIBILIDADE,
                "Para o critério NAO_SE_APLICA (inexigibilidade) deve existir exatamente 1 proposta, mas foram encontradas "
                        + propostas.size());
        return propostas.get(0);
    }
}
