package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.validation.Validator;

/**
 * Base dos critérios que disputam por um valor numérico da proposta. Vence a melhor proposta
 * segundo a ordem da subclasse; em empate, vence a proposta enviada primeiro.
 */
public abstract class ApurarVencedorPorComparacaoStrategy implements IApurarVencedorStrategy {

    @Override
    public Proposta apurar(List<Proposta> propostas) {
        propostas.forEach(proposta -> Validator.notNull(valorEmDisputa(proposta), mensagemValorAusente()));

        Comparator<Proposta> melhorPrimeiro = Comparator.comparing(this::valorEmDisputa, ordemDoMelhorParaOPior())
                .thenComparing(Proposta::getDataEnvio);

        return propostas.stream()
                .min(melhorPrimeiro)
                .orElseThrow(() -> new NegocioException("Não é possível apurar o vencedor sem propostas registradas"));
    }

    protected abstract BigDecimal valorEmDisputa(Proposta proposta);

    protected abstract Comparator<BigDecimal> ordemDoMelhorParaOPior();

    protected abstract String mensagemValorAusente();
}
