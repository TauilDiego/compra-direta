package br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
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

class CriterioMenorPrecoStrategyTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 10, 0);

    private CriterioMenorPrecoStrategy criterioMenorPrecoStrategy;

    @BeforeEach
    void setUp() {
        criterioMenorPrecoStrategy = CriterioMenorPrecoStrategy.builder().build();
    }

    @Test
    void deveDeclararCriterioMenorPrecoQuandoConsultadaTest() {
        assertEquals(CriterioJulgamento.MENOR_PRECO, criterioMenorPrecoStrategy.getCriterioJulgamento());
    }

    @Test
    void deveApurarPropostaDeMenorValorQuandoHaVariasPropostasTest() {
        List<Proposta> propostas = List.of(
                proposta(1L, "950.00", AGORA),
                proposta(2L, "870.50", AGORA.plusHours(1)),
                proposta(3L, "910.00", AGORA.plusHours(2)));

        Proposta vencedora = criterioMenorPrecoStrategy.apurarVencedor(propostas);

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveApurarPropostaEnviadaPrimeiroQuandoHaEmpateDeValorTest() {
        List<Proposta> propostas = List.of(
                proposta(1L, "870.50", AGORA.plusHours(1)),
                proposta(2L, "870.50", AGORA));

        Proposta vencedora = criterioMenorPrecoStrategy.apurarVencedor(propostas);

        assertEquals(2L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveLancarNegocioExceptionQuandoPropostaSemValorPropostoTest() {
        List<Proposta> propostas = List.of(proposta(1L, "950.00", AGORA), proposta(2L, null, AGORA));

        assertThrows(NegocioException.class, () -> criterioMenorPrecoStrategy.apurarVencedor(propostas));
    }

    @Test
    void deveAceitarPropostaQuandoValorPropostoMaiorQueZeroTest() {
        Proposta proposta = proposta(1L, "100.00", AGORA);

        assertDoesNotThrow(() -> criterioMenorPrecoStrategy.validarProposta(proposta));
    }

    @Test
    void deveRecusarPropostaQuandoValorPropostoAusenteTest() {
        Proposta proposta = proposta(1L, null, AGORA);

        NegocioException excecao = assertThrows(NegocioException.class,
                () -> criterioMenorPrecoStrategy.validarProposta(proposta));

        assertEquals("O valor proposto é obrigatório para o critério MENOR_PRECO", excecao.getMessage());
    }

    @Test
    void deveRecusarPropostaQuandoValorPropostoNaoEhMaiorQueZeroTest() {
        Proposta proposta = proposta(1L, "0", AGORA);

        NegocioException excecao = assertThrows(NegocioException.class,
                () -> criterioMenorPrecoStrategy.validarProposta(proposta));

        assertEquals("O valor proposto deve ser maior que zero", excecao.getMessage());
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
