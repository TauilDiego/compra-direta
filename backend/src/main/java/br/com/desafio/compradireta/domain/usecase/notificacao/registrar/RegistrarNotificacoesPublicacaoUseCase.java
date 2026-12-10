package br.com.desafio.compradireta.domain.usecase.notificacao.registrar;

import java.time.LocalDateTime;

import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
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
 * Mensagem obsoleta (compra que já não aceita proposta) é descartada sem erro (MSG-12).
 */
@Builder
public class RegistrarNotificacoesPublicacaoUseCase {

    private final ICompraDiretaDataProvider compraDiretaDataProvider;
    private final INotificacaoFornecedorDataProvider notificacaoFornecedorDataProvider;

    public RegistrarNotificacoesPublicacaoOutput executar(Long compraDiretaId) {
        CompraDireta compraDireta = compraDiretaDataProvider.buscarPorId(compraDiretaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Compra direta não encontrada"));

        // A mensagem diz que a compra FOI publicada; aqui se confere se ela AINDA aceita proposta.
        // Se foi cancelada ou homologada enquanto esperava na fila, não há a quem convidar. Não é
        // erro: a mensagem é confirmada sem retry nem DLQ (mensageria.md, MSG-12).
        if (compraDireta.getStatus() != StatusCompraDireta.PUBLICADA
                && compraDireta.getStatus() != StatusCompraDireta.EM_JULGAMENTO) {
            return RegistrarNotificacoesPublicacaoOutput.builder()
                    .compraDiretaId(compraDireta.getId())
                    .notificacoesRegistradas(0)
                    .notificacoesJaExistentes(0)
                    .ignoradaPorStatus(true)
                    .statusCompraDireta(compraDireta.getStatus())
                    .build();
        }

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
                .ignoradaPorStatus(false)
                .statusCompraDireta(compraDireta.getStatus())
                .build();
    }
}
