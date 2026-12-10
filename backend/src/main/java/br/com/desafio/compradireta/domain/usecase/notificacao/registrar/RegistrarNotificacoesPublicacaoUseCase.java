package br.com.desafio.compradireta.domain.usecase.notificacao.registrar;

import java.time.LocalDateTime;

import br.com.desafio.compradireta.domain.constant.StatusNotificacao;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDiretaFornecedor;
import br.com.desafio.compradireta.domain.entity.entities.NotificacaoFornecedor;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.INotificacaoFornecedorDataProvider;
import lombok.Builder;

/**
 * Registra a notificação de publicação para cada fornecedor convidado. Chamado pelo consumidor
 * da fila. É idempotente: fornecedor já notificado nesta compra é ignorado (mensageria.md, MSG-10).
 */
@Builder
public class RegistrarNotificacoesPublicacaoUseCase {

    private final ICompraDiretaDataProvider compraDiretaDataProvider;
    private final INotificacaoFornecedorDataProvider notificacaoFornecedorDataProvider;

    public RegistrarNotificacoesPublicacaoOutput executar(Long compraDiretaId) {
        CompraDireta compraDireta = compraDiretaDataProvider.buscarPorId(compraDiretaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Compra direta não encontrada"));

        int registradas = 0;
        int jaExistentes = 0;
        for (CompraDiretaFornecedor convite : compraDireta.getFornecedoresConvidados()) {
            if (notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(compraDireta.getId(),
                    convite.getFornecedor().getId())) {
                jaExistentes++;
                continue;
            }
            notificacaoFornecedorDataProvider.salvar(NotificacaoFornecedor.builder()
                    .compraDireta(compraDireta)
                    .fornecedor(convite.getFornecedor())
                    .dataEnvio(LocalDateTime.now())
                    .status(StatusNotificacao.ENVIADA)
                    .build());
            registradas++;
        }

        return RegistrarNotificacoesPublicacaoOutput.builder()
                .compraDiretaId(compraDireta.getId())
                .notificacoesRegistradas(registradas)
                .notificacoesJaExistentes(jaExistentes)
                .build();
    }
}
