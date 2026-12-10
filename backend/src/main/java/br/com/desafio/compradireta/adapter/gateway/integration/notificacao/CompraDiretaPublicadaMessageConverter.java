package br.com.desafio.compradireta.adapter.gateway.integration.notificacao;

import java.time.LocalDateTime;

import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;

public final class CompraDiretaPublicadaMessageConverter {

    private CompraDiretaPublicadaMessageConverter() {
    }

    public static CompraDiretaPublicadaMessage converter(CompraDireta compraDireta, LocalDateTime dataPublicacao) {
        return CompraDiretaPublicadaMessage.builder()
                .compraDiretaId(compraDireta.getId())
                .numero(compraDireta.getNumero())
                .dataPublicacao(dataPublicacao)
                .build();
    }
}
