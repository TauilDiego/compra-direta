package br.com.desafio.compradireta.domain.usecase.notificacao.registrar;

import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class RegistrarNotificacoesPublicacaoOutput {

    private Long compraDiretaId;
    private int notificacoesRegistradas;
    private int notificacoesJaExistentes;
    private boolean ignoradaPorStatus;
    private StatusCompraDireta statusCompraDireta;
}
