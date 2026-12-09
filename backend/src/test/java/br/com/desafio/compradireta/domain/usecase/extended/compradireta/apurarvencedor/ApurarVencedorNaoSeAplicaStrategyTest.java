package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

class ApurarVencedorNaoSeAplicaStrategyTest {

    private ApurarVencedorNaoSeAplicaStrategy apurarVencedorNaoSeAplicaStrategy;

    @BeforeEach
    void setUp() {
        apurarVencedorNaoSeAplicaStrategy = ApurarVencedorNaoSeAplicaStrategy.builder().build();
    }

    @Test
    void deveDeclararCriterioNaoSeAplicaQuandoConsultadaTest() {
        assertEquals(CriterioJulgamento.NAO_SE_APLICA, apurarVencedorNaoSeAplicaStrategy.getCriterioJulgamento());
    }

    @Test
    void deveApurarPropostaUnicaQuandoExisteExatamenteUmaPropostaTest() {
        Proposta propostaUnica = proposta(7L);

        Proposta vencedora = apurarVencedorNaoSeAplicaStrategy.apurar(List.of(propostaUnica));

        assertSame(propostaUnica, vencedora);
    }

    @Test
    void deveLancarNegocioExceptionQuandoExisteMaisDeUmaPropostaTest() {
        List<Proposta> propostas = List.of(proposta(7L), proposta(8L));

        assertThrows(NegocioException.class, () -> apurarVencedorNaoSeAplicaStrategy.apurar(propostas));
    }

    @Test
    void deveLancarNegocioExceptionQuandoNaoExistePropostaTest() {
        assertThrows(NegocioException.class, () -> apurarVencedorNaoSeAplicaStrategy.apurar(List.of()));
    }

    private Proposta proposta(Long fornecedorId) {
        return Proposta.builder()
                .fornecedor(Fornecedor.builder().id(fornecedorId).build())
                .prazoEntregaDias(30)
                .dataEnvio(LocalDateTime.of(2026, 12, 1, 10, 0))
                .build();
    }
}
