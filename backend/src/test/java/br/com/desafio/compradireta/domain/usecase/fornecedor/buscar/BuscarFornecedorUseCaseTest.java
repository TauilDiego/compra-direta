package br.com.desafio.compradireta.domain.usecase.fornecedor.buscar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.desafio.compradireta.domain.constant.TipoFornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.IFornecedorDataProvider;
import br.com.desafio.compradireta.domain.usecase.fornecedor.dto.FornecedorOutput;

@ExtendWith(MockitoExtension.class)
class BuscarFornecedorUseCaseTest {

    @Mock
    private IFornecedorDataProvider fornecedorDataProvider;

    private BuscarFornecedorUseCase buscarFornecedorUseCase;

    @BeforeEach
    void setUp() {
        buscarFornecedorUseCase = BuscarFornecedorUseCase.builder()
                .fornecedorDataProvider(fornecedorDataProvider)
                .build();
    }

    @Test
    void deveRetornarFornecedorQuandoFornecedorExisteTest() {
        when(fornecedorDataProvider.buscarPorId(1L)).thenReturn(Optional.of(fornecedorAtivo()));

        FornecedorOutput output = buscarFornecedorUseCase.executar(1L);

        assertEquals(1L, output.getId());
        assertEquals("Alpha Comércio Ltda", output.getRazaoSocial());
        assertEquals("12345678000190", output.getCpfCnpj());
        assertEquals(TipoFornecedor.PESSOA_JURIDICA, output.getTipoFornecedor());
        assertEquals("alpha@teste.com", output.getEmail());
        assertEquals("11999990000", output.getTelefone());
        assertTrue(output.isAtivo());
    }

    @Test
    void deveLancarRecursoNaoEncontradoExceptionQuandoFornecedorNaoExisteTest() {
        when(fornecedorDataProvider.buscarPorId(99L)).thenReturn(Optional.empty());

        RecursoNaoEncontradoException exception = assertThrows(RecursoNaoEncontradoException.class,
                () -> buscarFornecedorUseCase.executar(99L));

        assertEquals("Fornecedor não encontrado", exception.getMessage());
    }

    private Fornecedor fornecedorAtivo() {
        return Fornecedor.builder()
                .id(1L)
                .razaoSocial("Alpha Comércio Ltda")
                .cpfCnpj("12345678000190")
                .tipoFornecedor(TipoFornecedor.PESSOA_JURIDICA)
                .email("alpha@teste.com")
                .telefone("11999990000")
                .ativo(true)
                .build();
    }
}
