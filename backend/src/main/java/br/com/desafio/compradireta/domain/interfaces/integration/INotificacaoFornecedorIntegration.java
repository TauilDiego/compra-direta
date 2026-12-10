package br.com.desafio.compradireta.domain.interfaces.integration;

import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;

public interface INotificacaoFornecedorIntegration {

    void notificarPublicacao(CompraDireta compraDireta);
}
