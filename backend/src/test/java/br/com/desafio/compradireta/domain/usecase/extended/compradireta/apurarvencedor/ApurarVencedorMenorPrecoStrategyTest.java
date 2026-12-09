package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.NegocioException;

class ApurarVencedorMenorPrecoStrategyTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 10, 0);

    private ApurarVencedorMenorPrecoStrategy apurarVencedorMenorPrecoStrategy;

    @BeforeEach
    void setUp() {
        apurarVencedorMenorPrecoStrategy = ApurarVencedorMenorPrecoStrategy.builder().build();
    }

    @Test
    void deveDeclararCriterioMenorPrecoQuandoConsultadaTest() {
        assertEquals(CriterioJulgamento.MENOR_PRECO, apurarVencedorMenorPrecoStrategy.getCriterioJulgamento());
    }

    @Test
    void deveApurarPropostaDeMenorValorQuandoHaVariasPropostasTest() {
        List<Proposta> propostas = List.of(
                proposta(1L, "950.00", AGORA),
                proposta(2L, "870.50", AGORA.plusHours(1)),
                proposta(3L, "910.00", AGORA.plusHours(2)));

        Proposta vencedora = apurarVencedorMenorPrecoStrategy.apurar(propostas);

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveApurarPropostaEnviadaPrimeiroQuandoHaEmpateDeValorTest() {
        List<Proposta> propostas = List.of(
                proposta(1L, "870.50", AGORA.plusHours(1)),
                proposta(2L, "870.50", AGORA));

        Proposta vencedora = apurarVencedorMenorPrecoStrategy.apurar(propostas);

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveLancarNegocioExceptionQuandoPropostaSemValorPropostoTest() {
        List<Proposta> propostas = List.of(proposta(1L, "950.00", AGORA), proposta(2L, null, AGORA));

        assertThrows(NegocioException.class, () -> apurarVencedorMenorPrecoStrategy.apurar(propostas));
    }

    private Proposta proposta(Long fornecedorId, String valorProposto, LocalDateTime dataEnvio) {
        return Proposta.builder()
                .fornecedor(Fornecedor.builder().id(fornecedorId).build())
                .valorProposto(valorProposto == null ? null : new BigDecimal(valorProposto))
                .prazoEntregaDias(10)
                .dataEnvio(dataEnvio)
                .build();
    }
}
