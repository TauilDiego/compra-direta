package br.com.desafio.compradireta.domain.usecase.fornecedor.dto;

import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;

public final class FornecedorOutputConverter {

    private FornecedorOutputConverter() {
    }

    public static FornecedorOutput converter(Fornecedor fornecedor) {
        return FornecedorOutput.builder()
                .id(fornecedor.getId())
                .razaoSocial(fornecedor.getRazaoSocial())
                .cpfCnpj(fornecedor.getCpfCnpj())
                .tipoFornecedor(fornecedor.getTipoFornecedor())
                .email(fornecedor.getEmail())
                .telefone(fornecedor.getTelefone())
                .ativo(fornecedor.isAtivo())
                .build();
    }
}
