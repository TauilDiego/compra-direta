package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import java.util.List;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

/**
 * Inexigibilidade: não há disputa. A única proposta, da fonte exclusiva, é a vencedora.
 */
@Builder
public class ApurarVencedorNaoSeAplicaStrategy implements IApurarVencedorStrategy {

    private static final int PROPOSTAS_INEXIGIBILIDADE = 1;

    @Override
    public CriterioJulgamento getCriterioJulgamento() {
        return CriterioJulgamento.NAO_SE_APLICA;
    }

    @Override
    public Proposta apurar(List<Proposta> propostas) {
        Validator.isTrue(propostas.size() == PROPOSTAS_INEXIGIBILIDADE,
                "Para o critério NAO_SE_APLICA (inexigibilidade) deve existir exatamente 1 proposta, mas foram encontradas "
                        + propostas.size());
        return propostas.get(0);
    }
}
