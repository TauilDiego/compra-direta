package br.com.desafio.compradireta.adapter.entrypoint.consumer.compradireta;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import br.com.desafio.compradireta.adapter.gateway.integration.notificacao.CompraDiretaPublicadaMessage;
import br.com.desafio.compradireta.domain.usecase.notificacao.registrar.RegistrarNotificacoesPublicacaoOutput;
import br.com.desafio.compradireta.domain.usecase.notificacao.registrar.RegistrarNotificacoesPublicacaoUseCase;
import lombok.RequiredArgsConstructor;

/**
 * Entrypoint da fila, fino como um controller (mensageria.md, MSG-09). Exceções sobem para o
 * container, que retenta e, esgotadas as tentativas, manda a mensagem para a DLQ (MSG-07).
 */
@Component
@RequiredArgsConstructor
public class CompraDiretaPublicadaConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(CompraDiretaPublicadaConsumer.class);

    private final RegistrarNotificacoesPublicacaoUseCase registrarNotificacoesPublicacaoUseCase;

    @RabbitListener(queues = "${compra-direta.mensageria.fila-notificacao}")
    public void receber(CompraDiretaPublicadaMessage mensagem) {
        RegistrarNotificacoesPublicacaoOutput output =
                registrarNotificacoesPublicacaoUseCase.executar(mensagem.getCompraDiretaId());
        if (output.isIgnoradaPorStatus()) {
            LOGGER.info("Compra direta {} ({}) ignorada: status {}, nenhuma notificação registrada",
                    mensagem.getCompraDiretaId(), mensagem.getNumero(), output.getStatusCompraDireta());
            return;
        }
        LOGGER.info("Compra direta {} ({}) publicada: {} notificação(ões) registrada(s), {} já existente(s)",
                mensagem.getCompraDiretaId(), mensagem.getNumero(), output.getNotificacoesRegistradas(),
                output.getNotificacoesJaExistentes());
    }
}
