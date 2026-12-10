package br.com.desafio.compradireta.adapter.gateway.integration.notificacao;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Contrato do evento "compra direta publicada" na fila (JSON). Só ids e dados mínimos: o
 * consumidor relê o estado atual pelo banco (mensageria.md, MSG-08).
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompraDiretaPublicadaMessage {

    private Long compraDiretaId;
    private String numero;
    private LocalDateTime dataPublicacao;
}
