package br.com.desafio.compradireta.domain.usecase.fornecedor.buscar;

import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.IFornecedorDataProvider;
import br.com.desafio.compradireta.domain.usecase.fornecedor.dto.FornecedorOutput;
import br.com.desafio.compradireta.domain.usecase.fornecedor.dto.FornecedorOutputConverter;
import lombok.Builder;

@Builder
public class BuscarFornecedorUseCase {

    private final IFornecedorDataProvider fornecedorDataProvider;

    public FornecedorOutput executar(Long id) {
        Fornecedor fornecedor = fornecedorDataProvider.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Fornecedor não encontrado"));

        return FornecedorOutputConverter.converter(fornecedor);
    }
}
