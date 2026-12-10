package br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.validation.Validator;

/**
 * Base dos critérios que disputam por um valor numérico da proposta. A proposta precisa trazer esse
 * valor, maior que zero. Vence a melhor segundo a ordem da subclasse e, em empate, a enviada primeiro.
 */
public abstract class CriterioPorComparacaoStrategy implements ICriterioJulgamentoStrategy {

    @Override
    public void validarProposta(Proposta proposta) {
        BigDecimal valor = valorEmDisputa(proposta);
        Validator.notNull(valor, "O " + nomeDoValor() + " é obrigatório para o critério " + getCriterioJulgamento());
        Validator.isTrue(valor.signum() > 0, "O " + nomeDoValor() + " deve ser maior que zero");
    }

    @Override
    public Proposta apurarVencedor(List<Proposta> propostas) {
        propostas.forEach(proposta -> Validator.notNull(valorEmDisputa(proposta),
                "Todas as propostas devem ter " + nomeDoValor() + " para o critério " + getCriterioJulgamento()));

        Comparator<Proposta> melhorPrimeiro = Comparator.comparing(this::valorEmDisputa, ordemDoMelhorParaOPior())
                .thenComparing(Proposta::getDataEnvio);

        return propostas.stream()
                .min(melhorPrimeiro)
                .orElseThrow(() -> new NegocioException("Não é possível apurar o vencedor sem propostas registradas"));
    }

    protected abstract BigDecimal valorEmDisputa(Proposta proposta);

    /** Nome do valor nas mensagens, com artigo masculino: "O {nome} é obrigatório...". */
    protected abstract String nomeDoValor();

    protected abstract Comparator<BigDecimal> ordemDoMelhorParaOPior();
}
