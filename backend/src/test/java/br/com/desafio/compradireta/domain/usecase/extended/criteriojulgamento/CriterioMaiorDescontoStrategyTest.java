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

class CriterioMaiorDescontoStrategyTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 10, 0);

    private CriterioMaiorDescontoStrategy criterioMaiorDescontoStrategy;

    @BeforeEach
    void setUp() {
        criterioMaiorDescontoStrategy = CriterioMaiorDescontoStrategy.builder().build();
    }

    @Test
    void deveDeclararCriterioMaiorDescontoQuandoConsultadaTest() {
        assertEquals(CriterioJulgamento.MAIOR_DESCONTO, criterioMaiorDescontoStrategy.getCriterioJulgamento());
    }

    @Test
    void deveApurarPropostaDeMaiorDescontoQuandoHaVariasPropostasTest() {
        List<Proposta> propostas = List.of(
                proposta(4L, "8.50", AGORA),
                proposta(5L, "12.00", AGORA.plusHours(1)),
                proposta(6L, "10.00", AGORA.plusHours(2)));

        Proposta vencedora = criterioMaiorDescontoStrategy.apurarVencedor(propostas);

        assertEquals(5L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveApurarPropostaEnviadaPrimeiroQuandoHaEmpateDeDescontoTest() {
        List<Proposta> propostas = List.of(
                proposta(4L, "12.00", AGORA.plusHours(1)),
                proposta(5L, "12.00", AGORA));

        Proposta vencedora = criterioMaiorDescontoStrategy.apurarVencedor(propostas);

        assertEquals(5L, vencedora.getFornecedor().getId());
    }

    @Test
    void deveLancarNegocioExceptionQuandoPropostaSemPercentualDescontoTest() {
        List<Proposta> propostas = List.of(proposta(4L, "8.50", AGORA), proposta(5L, null, AGORA));

        assertThrows(NegocioException.class, () -> criterioMaiorDescontoStrategy.apurarVencedor(propostas));
    }

    @Test
    void deveAceitarPropostaQuandoPercentualDescontoMaiorQueZeroTest() {
        Proposta proposta = proposta(4L, "10.00", AGORA);

        assertDoesNotThrow(() -> criterioMaiorDescontoStrategy.validarProposta(proposta));
    }

    @Test
    void deveRecusarPropostaQuandoPercentualDescontoAusenteTest() {
        Proposta proposta = proposta(4L, null, AGORA);

        NegocioException excecao = assertThrows(NegocioException.class,
                () -> criterioMaiorDescontoStrategy.validarProposta(proposta));

        assertEquals("O percentual de desconto é obrigatório para o critério MAIOR_DESCONTO", excecao.getMessage());
    }

    @Test
    void deveRecusarPropostaQuandoPercentualDescontoNaoEhMaiorQueZeroTest() {
        Proposta proposta = proposta(4L, "-1", AGORA);

        NegocioException excecao = assertThrows(NegocioException.class,
                () -> criterioMaiorDescontoStrategy.validarProposta(proposta));

        assertEquals("O percentual de desconto deve ser maior que zero", excecao.getMessage());
    }

    private Proposta proposta(Long fornecedorId, String percentualDesconto, LocalDateTime dataEnvio) {
        return Proposta.builder()
                .fornecedor(Fornecedor.builder().id(fornecedorId).build())
                .percentualDesconto(percentualDesconto == null ? null : new BigDecimal(percentualDesconto))
                .prazoEntregaDias(10)
                .dataEnvio(dataEnvio)
                .build();
    }
}
