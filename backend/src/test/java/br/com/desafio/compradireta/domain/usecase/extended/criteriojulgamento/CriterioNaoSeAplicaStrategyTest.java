package br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.NegocioException;

class CriterioNaoSeAplicaStrategyTest {

    private CriterioNaoSeAplicaStrategy criterioNaoSeAplicaStrategy;

    @BeforeEach
    void setUp() {
        criterioNaoSeAplicaStrategy = CriterioNaoSeAplicaStrategy.builder().build();
    }

    @Test
    void deveDeclararCriterioNaoSeAplicaQuandoConsultadaTest() {
        assertEquals(CriterioJulgamento.NAO_SE_APLICA, criterioNaoSeAplicaStrategy.getCriterioJulgamento());
    }

    @Test
    void deveApurarPropostaUnicaQuandoExisteExatamenteUmaPropostaTest() {
        Proposta propostaUnica = proposta(7L);

        Proposta vencedora = criterioNaoSeAplicaStrategy.apurarVencedor(List.of(propostaUnica));

        assertSame(propostaUnica, vencedora);
    }

    @Test
    void deveLancarNegocioExceptionQuandoExisteMaisDeUmaPropostaTest() {
        List<Proposta> propostas = List.of(proposta(7L), proposta(8L));

        assertThrows(NegocioException.class, () -> criterioNaoSeAplicaStrategy.apurarVencedor(propostas));
    }

    @Test
    void deveLancarNegocioExceptionQuandoNaoExistePropostaTest() {
        assertThrows(NegocioException.class, () -> criterioNaoSeAplicaStrategy.apurarVencedor(List.of()));
    }

    @Test
    void deveAceitarPropostaQuandoNaoTemValorNemDescontoTest() {
        Proposta proposta = proposta(7L);

        assertDoesNotThrow(() -> criterioNaoSeAplicaStrategy.validarProposta(proposta));
    }

    private Proposta proposta(Long fornecedorId) {
        return Proposta.builder()
                .fornecedor(Fornecedor.builder().id(fornecedorId).build())
                .prazoEntregaDias(30)
                .dataEnvio(LocalDateTime.of(2026, 12, 1, 10, 0))
                .build();
    }
}
