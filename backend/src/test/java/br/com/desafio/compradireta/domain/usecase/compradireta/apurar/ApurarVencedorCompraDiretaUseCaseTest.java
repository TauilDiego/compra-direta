package br.com.desafio.compradireta.domain.usecase.compradireta.apurar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.NegocioException;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.IPropostaDataProvider;
import br.com.desafio.compradireta.domain.usecase.compradireta.dto.CompraDiretaResumoOutput;
import br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento.CriterioJulgamentoStrategyResolver;
import br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento.ICriterioJulgamentoStrategy;

@ExtendWith(MockitoExtension.class)
class ApurarVencedorCompraDiretaUseCaseTest {

    @Mock
    private ICompraDiretaDataProvider compraDiretaDataProvider;
    @Mock
    private IPropostaDataProvider propostaDataProvider;
    @Mock
    private CriterioJulgamentoStrategyResolver criterioJulgamentoStrategyResolver;
    @Mock
    private ICriterioJulgamentoStrategy criterioJulgamentoStrategy;

    private ApurarVencedorCompraDiretaUseCase apurarVencedorCompraDiretaUseCase;

    @BeforeEach
    void setUp() {
        apurarVencedorCompraDiretaUseCase = ApurarVencedorCompraDiretaUseCase.builder()
                .compraDiretaDataProvider(compraDiretaDataProvider)
                .propostaDataProvider(propostaDataProvider)
                .criterioJulgamentoStrategyResolver(criterioJulgamentoStrategyResolver)
                .build();
    }

    @Test
    void deveHomologarCompraComFornecedorVencedorQuandoEstrategiaDoCriterioApuraVencedorTest() {
        Fornecedor vencedor = Fornecedor.builder().id(2L).razaoSocial("Beta").build();
        CompraDireta compraDireta = compraDireta(StatusCompraDireta.PUBLICADA, CriterioJulgamento.MENOR_PRECO);
        List<Proposta> propostas = List.of(proposta(Fornecedor.builder().id(1L).build()), proposta(vencedor));
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(propostaDataProvider.listarPorCompraDireta(10L)).thenReturn(propostas);
        when(criterioJulgamentoStrategyResolver.resolver(CriterioJulgamento.MENOR_PRECO)).thenReturn(criterioJulgamentoStrategy);
        when(criterioJulgamentoStrategy.apurarVencedor(propostas)).thenReturn(propostas.get(1));
        when(compraDiretaDataProvider.salvar(any(CompraDireta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CompraDiretaResumoOutput output = apurarVencedorCompraDiretaUseCase.executar(10L);

        ArgumentCaptor<CompraDireta> captor = ArgumentCaptor.forClass(CompraDireta.class);
        verify(compraDiretaDataProvider).salvar(captor.capture());
        assertEquals(StatusCompraDireta.HOMOLOGADA, output.getStatus());
        assertEquals(2L, captor.getValue().getFornecedorVencedor().getId());
        assertNotNull(captor.getValue().getDataHomologacao());
    }

    @Test
    void deveHomologarCompraQuandoCompraEstaEmJulgamentoTest() {
        Fornecedor vencedor = Fornecedor.builder().id(7L).build();
        CompraDireta compraDireta = compraDireta(StatusCompraDireta.EM_JULGAMENTO, CriterioJulgamento.NAO_SE_APLICA);
        List<Proposta> propostas = List.of(proposta(vencedor));
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(propostaDataProvider.listarPorCompraDireta(10L)).thenReturn(propostas);
        when(criterioJulgamentoStrategyResolver.resolver(CriterioJulgamento.NAO_SE_APLICA)).thenReturn(criterioJulgamentoStrategy);
        when(criterioJulgamentoStrategy.apurarVencedor(propostas)).thenReturn(propostas.get(0));
        when(compraDiretaDataProvider.salvar(any(CompraDireta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CompraDiretaResumoOutput output = apurarVencedorCompraDiretaUseCase.executar(10L);

        assertEquals(StatusCompraDireta.HOMOLOGADA, output.getStatus());
    }

    @Test
    void deveLancarNegocioExceptionQuandoCompraNaoEstaPublicadaTest() {
        CompraDireta compraDireta = compraDireta(StatusCompraDireta.RASCUNHO, CriterioJulgamento.MENOR_PRECO);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));

        assertThrows(NegocioException.class, () -> apurarVencedorCompraDiretaUseCase.executar(10L));

        verify(compraDiretaDataProvider, never()).salvar(any(CompraDireta.class));
    }

    @Test
    void deveLancarNegocioExceptionQuandoNaoHaPropostasRegistradasTest() {
        CompraDireta compraDireta = compraDireta(StatusCompraDireta.PUBLICADA, CriterioJulgamento.MENOR_PRECO);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(propostaDataProvider.listarPorCompraDireta(10L)).thenReturn(List.of());

        assertThrows(NegocioException.class, () -> apurarVencedorCompraDiretaUseCase.executar(10L));

        verify(compraDiretaDataProvider, never()).salvar(any(CompraDireta.class));
    }

    @Test
    void deveNaoHomologarQuandoEstrategiaRecusaAsPropostasTest() {
        CompraDireta compraDireta = compraDireta(StatusCompraDireta.PUBLICADA, CriterioJulgamento.NAO_SE_APLICA);
        List<Proposta> propostas = List.of(proposta(Fornecedor.builder().id(7L).build()),
                proposta(Fornecedor.builder().id(8L).build()));
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(propostaDataProvider.listarPorCompraDireta(10L)).thenReturn(propostas);
        when(criterioJulgamentoStrategyResolver.resolver(CriterioJulgamento.NAO_SE_APLICA)).thenReturn(criterioJulgamentoStrategy);
        when(criterioJulgamentoStrategy.apurarVencedor(propostas)).thenThrow(new NegocioException("mais de uma proposta"));

        assertThrows(NegocioException.class, () -> apurarVencedorCompraDiretaUseCase.executar(10L));

        verify(compraDiretaDataProvider, never()).salvar(any(CompraDireta.class));
    }

    @Test
    void deveLancarRecursoNaoEncontradoExceptionQuandoCompraNaoExisteTest() {
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> apurarVencedorCompraDiretaUseCase.executar(10L));
    }

    private CompraDireta compraDireta(StatusCompraDireta status, CriterioJulgamento criterioJulgamento) {
        return CompraDireta.builder()
                .id(10L)
                .numero("CD-0001/2026")
                .status(status)
                .criterioJulgamento(criterioJulgamento)
                .build();
    }

    private Proposta proposta(Fornecedor fornecedor) {
        return Proposta.builder()
                .fornecedor(fornecedor)
                .valorProposto(new BigDecimal("100.00"))
                .prazoEntregaDias(10)
                .build();
    }
}
