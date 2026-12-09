package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

/**
 * Indexa as estratégias registradas pelo critério que cada uma declara. Um critério novo entra
 * registrando uma implementação nova na factory, sem alterar esta classe nem o use case.
 */
public class ApurarVencedorStrategyResolver {

    private final Map<CriterioJulgamento, IApurarVencedorStrategy> estrategias = new EnumMap<>(CriterioJulgamento.class);

    @Builder
    public ApurarVencedorStrategyResolver(List<IApurarVencedorStrategy> estrategias) {
        estrategias.forEach(estrategia -> {
            IApurarVencedorStrategy anterior = this.estrategias.putIfAbsent(estrategia.getCriterioJulgamento(), estrategia);
            if (anterior != null) {
                throw new IllegalStateException(
                        "Mais de uma estratégia de apuração registrada para o critério " + estrategia.getCriterioJulgamento());
            }
        });
    }

    public IApurarVencedorStrategy resolver(CriterioJulgamento criterioJulgamento) {
        IApurarVencedorStrategy estrategia = estrategias.get(criterioJulgamento);
        Validator.notNull(estrategia, "Não há estratégia de apuração de vencedor para o critério " + criterioJulgamento);
        return estrategia;
    }
}
