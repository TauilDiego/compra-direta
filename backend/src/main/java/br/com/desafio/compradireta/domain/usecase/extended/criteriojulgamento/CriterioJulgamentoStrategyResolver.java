package br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

/**
 * Indexa as estratégias registradas pelo critério que cada uma declara. A estratégia de um critério
 * novo entra registrando uma implementação nova na factory, sem alterar esta classe nem a apuração
 * (o critério também precisa existir no enum e ser liberado na validação da modalidade e no
 * frontend; se disputar um valor novo, a proposta também precisa ganhar esse campo). Critério sem estratégia é recusado com NegocioException.
 */
public class CriterioJulgamentoStrategyResolver {

    private final Map<CriterioJulgamento, ICriterioJulgamentoStrategy> estrategias = new EnumMap<>(CriterioJulgamento.class);

    @Builder
    public CriterioJulgamentoStrategyResolver(List<ICriterioJulgamentoStrategy> estrategias) {
        estrategias.forEach(estrategia -> {
            ICriterioJulgamentoStrategy anterior = this.estrategias.putIfAbsent(estrategia.getCriterioJulgamento(), estrategia);
            if (anterior != null) {
                throw new IllegalStateException(
                        "Mais de uma estratégia registrada para o critério " + estrategia.getCriterioJulgamento());
            }
        });
    }

    public ICriterioJulgamentoStrategy resolver(CriterioJulgamento criterioJulgamento) {
        ICriterioJulgamentoStrategy estrategia = estrategias.get(criterioJulgamento);
        Validator.notNull(estrategia, "Não há estratégia registrada para o critério " + criterioJulgamento);
        return estrategia;
    }
}
