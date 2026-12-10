package br.com.desafio.compradireta.domain.usecase.proposta.registrar;

import java.time.LocalDate;
import java.time.LocalDateTime;

import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.IFornecedorDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.IPropostaDataProvider;
import br.com.desafio.compradireta.domain.usecase.extended.criteriojulgamento.CriterioJulgamentoStrategyResolver;
import br.com.desafio.compradireta.domain.usecase.proposta.dto.PropostaOutput;
import br.com.desafio.compradireta.domain.usecase.proposta.dto.PropostaOutputConverter;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

@Builder
public class RegistrarPropostaUseCase {

    private final ICompraDiretaDataProvider compraDiretaDataProvider;
    private final IFornecedorDataProvider fornecedorDataProvider;
    private final IPropostaDataProvider propostaDataProvider;
    private final CriterioJulgamentoStrategyResolver criterioJulgamentoStrategyResolver;

    public PropostaOutput executar(RegistrarPropostaInput input) {
        CompraDireta compraDireta = compraDiretaDataProvider.buscarPorId(input.getCompraDiretaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Compra direta não encontrada"));

        Validator.isTrue(compraDireta.getStatus() == StatusCompraDireta.PUBLICADA
                        || compraDireta.getStatus() == StatusCompraDireta.EM_JULGAMENTO,
                "Só é possível registrar propostas em compras diretas publicadas");
        Validator.isTrue(!LocalDate.now().isAfter(compraDireta.getDataLimitePropostas()),
                "O prazo para envio de propostas desta compra direta já expirou");

        Fornecedor fornecedor = fornecedorDataProvider.buscarPorId(input.getFornecedorId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Fornecedor não encontrado"));

        boolean convidado = compraDireta.getFornecedoresConvidados().stream()
                .anyMatch(convite -> convite.getFornecedor().getId().equals(fornecedor.getId()));
        Validator.isTrue(convidado, "O fornecedor não foi convidado para esta compra direta");

        boolean jaEnviouProposta = propostaDataProvider
                .buscarPorCompraDiretaEFornecedor(compraDireta.getId(), fornecedor.getId())
                .isPresent();
        Validator.isTrue(!jaEnviouProposta, "O fornecedor já enviou uma proposta para esta compra direta");

        Validator.notNull(input.getPrazoEntregaDias(), "O prazo de entrega é obrigatório");
        Validator.isTrue(input.getPrazoEntregaDias() > 0, "O prazo de entrega deve ser maior que zero");

        Proposta proposta = Proposta.builder()
                .compraDireta(compraDireta)
                .fornecedor(fornecedor)
                .valorProposto(input.getValorProposto())
                .percentualDesconto(input.getPercentualDesconto())
                .prazoEntregaDias(input.getPrazoEntregaDias())
                .dataEnvio(LocalDateTime.now())
                .build();

        // O que a proposta precisa trazer depende do critério (valor no menor preço, desconto no maior
        // desconto, nada na inexigibilidade). Antes isso era um if/else if por critério aqui. Agora cada
        // critério valida na própria estratégia, a mesma que apura o vencedor. Detalhe: com o if, um
        // critério novo não casava com nenhum ramo e a proposta entrava sem validação. Pelo resolvedor,
        // um critério sem estratégia é recusado (NegocioException).
        criterioJulgamentoStrategyResolver.resolver(compraDireta.getCriterioJulgamento()).validarProposta(proposta);

        Proposta propostaSalva = propostaDataProvider.salvar(proposta);

        return PropostaOutputConverter.converter(propostaSalva);
    }
}
