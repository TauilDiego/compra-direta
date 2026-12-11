<template>
	<div v-if="compra">
		<v-alert v-if="avisoEdicaoBloqueada" type="warning" text dismissible class="mb-4">
			Esta compra direta não está mais em Rascunho e por isso não pode ser editada.
		</v-alert>

		<v-btn text color="primary" class="voltar mb-2" to="/compras-diretas" exact>
			<v-icon left>mdi-chevron-left</v-icon>
			Compras diretas
		</v-btn>

		<div class="cabecalho mb-6">
			<div class="cabecalho-texto">
				<h1 class="titulo-pagina">{{ compra.objeto }}</h1>
				<p class="text--secondary mt-2 mb-0">
					{{ compra.numero }} · {{ modalidadeLabels[compra.modalidade] }} · Critério: {{ criterioLabels[compra.criterioJulgamento] }}
				</p>
			</div>
			<div class="acoes">
				<v-btn v-if="podeCancelar" color="red darken-3" outlined large @click="dialogCancelar = true">Cancelar compra</v-btn>
				<v-btn v-if="compra.status === STATUS.RASCUNHO" outlined large :to="`/compras-diretas/${compra.id}/editar`">Editar</v-btn>
				<v-btn v-if="compra.status === STATUS.RASCUNHO" color="primary" depressed large @click="dialogPublicar = true">
					Publicar
				</v-btn>
				<v-btn v-if="recebendoPropostas" color="primary" depressed large @click="dialogApurar = true">Apurar vencedor</v-btn>
			</div>
		</div>

		<v-sheet v-if="compra.status === STATUS.CANCELADA" color="red lighten-5" rounded="lg" class="pa-5 mb-6">
			<div class="titulo-secao red--text text--darken-4">Compra cancelada</div>
			<div class="mt-1">Motivo: {{ compra.motivoCancelamento }}</div>
		</v-sheet>
		<LinhaDoTempo v-else :compra="compra" class="mb-6" />

		<v-sheet
			v-if="compra.status === STATUS.HOMOLOGADA"
			color="green lighten-5"
			rounded="lg"
			class="vencedor green--text text--darken-4 pa-6 mb-6"
			aria-label="Vencedor"
		>
			<v-avatar size="60" color="green darken-3">
				<v-icon dark large>mdi-trophy</v-icon>
			</v-avatar>
			<div class="vencedor-nome">
				<div>{{ tituloVencedor }}</div>
				<div class="destaque">{{ compra.fornecedorVencedor ? compra.fornecedorVencedor.razaoSocial : '-' }}</div>
				<div>Homologada em {{ formatarData(compra.dataHomologacao) }}</div>
			</div>
			<div v-if="propostaVencedora">
				<div v-if="propostaVencedora.valorProposto != null" class="destaque">{{ formatarMoeda(propostaVencedora.valorProposto) }}</div>
				<div v-if="propostaVencedora.percentualDesconto != null" class="destaque">
					{{ formatarNumero(propostaVencedora.percentualDesconto) }}% de desconto
				</div>
				<div>entrega em {{ formatarDias(propostaVencedora.prazoEntregaDias) }}</div>
			</div>
		</v-sheet>

		<v-row>
			<v-col cols="12" lg="8">
				<section class="mb-8">
					<div class="d-flex flex-wrap justify-space-between align-center mb-2">
						<h2 class="titulo-secao">Propostas</h2>
						<v-btn v-if="podeRegistrarProposta" outlined @click="dialogProposta = true">
							<v-icon left>mdi-plus</v-icon>
							Registrar proposta
						</v-btn>
					</div>
					<v-alert v-if="falhaPropostas" type="error" text>Não foi possível carregar as propostas. Recarregue a página.</v-alert>
					<div v-else-if="propostas.length === 0" class="vazio text--secondary">{{ textoSemPropostas }}</div>
					<v-simple-table v-else>
						<thead>
							<tr>
								<th>Fornecedor</th>
								<th v-if="mostrarValor" class="text-right">Valor proposto</th>
								<th v-if="mostrarDesconto" class="text-right">Desconto</th>
								<th class="text-right">Entrega</th>
								<th class="text-right">Enviada em</th>
							</tr>
						</thead>
						<tbody>
							<tr
								v-for="proposta in propostas"
								:key="proposta.id"
								:class="{ 'green lighten-5 font-weight-bold': proposta === propostaVencedora }"
							>
								<td>
									<v-icon v-if="proposta === propostaVencedora" small color="green darken-3" class="mr-1" title="Vencedor">
										mdi-trophy
									</v-icon>
									{{ proposta.fornecedorNome }}
								</td>
								<td v-if="mostrarValor" class="text-right text-no-wrap">
									{{ proposta.valorProposto != null ? formatarMoeda(proposta.valorProposto) : '-' }}
								</td>
								<td v-if="mostrarDesconto" class="text-right text-no-wrap">
									{{ proposta.percentualDesconto != null ? `${formatarNumero(proposta.percentualDesconto)}%` : '-' }}
								</td>
								<td class="text-right text-no-wrap">{{ formatarDias(proposta.prazoEntregaDias) }}</td>
								<td class="text-right text-no-wrap">{{ formatarData(proposta.dataEnvio) }}</td>
							</tr>
						</tbody>
					</v-simple-table>
				</section>

				<section>
					<h2 class="titulo-secao mb-2">Itens</h2>
					<v-simple-table>
						<thead>
							<tr>
								<th>Descrição</th>
								<th class="text-right">Quantidade</th>
								<th class="text-right">Valor unitário</th>
								<th class="text-right">Total</th>
							</tr>
						</thead>
						<tbody>
							<tr v-for="item in compra.itens" :key="item.id">
								<td>{{ item.descricao }}</td>
								<td class="text-right text-no-wrap">{{ formatarNumero(item.quantidade) }} {{ item.unidadeMedida }}</td>
								<td class="text-right text-no-wrap">{{ formatarMoeda(item.valorUnitarioEstimado) }}</td>
								<td class="text-right text-no-wrap">{{ formatarMoeda(item.valorTotalEstimado) }}</td>
							</tr>
						</tbody>
						<tfoot>
							<tr class="font-weight-bold">
								<td colspan="3">Valor estimado total</td>
								<td class="text-right text-no-wrap">{{ formatarMoeda(compra.valorEstimadoTotal) }}</td>
							</tr>
						</tfoot>
					</v-simple-table>
				</section>
			</v-col>

			<v-col cols="12" lg="4" class="pl-lg-8">
				<section class="mb-8">
					<h2 class="titulo-secao mb-2">Fornecedores convidados</h2>
					<ul class="convidados" aria-live="polite">
						<li v-for="convidado in convidados" :key="convidado.id" class="convidado">
							<div class="font-weight-bold">{{ convidado.razaoSocial }}</div>
							<div class="apoio text--secondary">{{ tipoFornecedorLabels[convidado.tipoFornecedor] }}</div>
							<div class="apoio text--secondary">{{ convidado.email }}</div>
							<div class="apoio font-weight-bold mt-1" :class="convidado.notificacao.cor">
								<v-icon v-if="convidado.notificacao.icone" small class="icone-situacao mr-1">
									{{ convidado.notificacao.icone }}
								</v-icon>
								{{ convidado.notificacao.texto }}
							</div>
						</li>
					</ul>
				</section>

				<section>
					<h2 class="titulo-secao mb-3">Dados da compra</h2>
					<dl class="dados">
						<div v-for="dado in dados" :key="dado.rotulo" :class="{ 'dado-largo': dado.largo }">
							<dt class="apoio text--secondary">{{ dado.rotulo }}</dt>
							<dd class="font-weight-medium">{{ dado.valor }}</dd>
						</div>
					</dl>
				</section>
			</v-col>
		</v-row>

		<RegistrarPropostaDialog
			v-model="dialogProposta"
			:criterio="compra.criterioJulgamento"
			:fornecedores="semProposta"
			:enviando="enviandoProposta"
			@enviar="enviarProposta"
		/>

		<ConfirmDialog
			v-model="dialogPublicar"
			title="Publicar compra"
			message="Deseja realmente publicar esta compra direta? Após publicada, ela não poderá mais ser editada."
			:carregando="processando"
			@confirmar="confirmarPublicar"
			@cancelar="dialogPublicar = false"
		/>

		<ConfirmDialog
			v-model="dialogApurar"
			title="Apurar vencedor"
			message="Deseja realmente apurar o vencedor desta compra direta com base nas propostas recebidas?"
			:carregando="processando"
			@confirmar="confirmarApurar"
			@cancelar="dialogApurar = false"
		/>

		<v-dialog v-model="dialogCancelar" max-width="500">
			<v-card>
				<v-card-title class="font-weight-bold">Cancelar compra</v-card-title>
				<v-card-text class="pt-2">
					<v-textarea
						v-model="motivoCancelamento"
						label="Motivo do cancelamento"
						rows="3"
						outlined
						:rules="[regras.obrigatorio]"
					/>
				</v-card-text>
				<v-card-actions class="px-6 pb-4">
					<v-spacer />
					<v-btn text class="px-4" :disabled="processando" @click="dialogCancelar = false">Voltar</v-btn>
					<v-btn
						color="red darken-3"
						:dark="!!motivoCancelamento"
						depressed
						class="px-4"
						:loading="processando"
						:disabled="!motivoCancelamento"
						@click="confirmarCancelar"
					>
						Confirmar cancelamento
					</v-btn>
				</v-card-actions>
			</v-card>
		</v-dialog>
	</div>
</template>

<script>
import ConfirmDialog from '@/views/components/ConfirmDialog.vue'
import LinhaDoTempo from '@/views/components/LinhaDoTempo.vue'
import RegistrarPropostaDialog from './RegistrarPropostaDialog.vue'
import { MODALIDADE_LABELS } from '@/core/constants/modalidade'
import { CRITERIO_JULGAMENTO as CRITERIO, CRITERIO_JULGAMENTO_LABELS } from '@/core/constants/criterio-julgamento'
import { STATUS_COMPRA_DIRETA as STATUS } from '@/core/constants/status-compra-direta'
import { STATUS_NOTIFICACAO } from '@/core/constants/status-notificacao'
import { TIPO_FORNECEDOR_LABELS } from '@/core/constants/tipo-fornecedor'
import { formatarMoeda, formatarData, formatarDataHora, formatarNumero } from '@/core/utils/formatadores'

// As notificações são gravadas pelo consumidor da fila, depois que a API já respondeu à publicação.
const INTERVALO_NOTIFICACOES_MS = 1000
const LIMITE_NOTIFICACOES_MS = 15000

export default {
	name: 'CompraDiretaDetalhe',

	components: { ConfirmDialog, LinhaDoTempo, RegistrarPropostaDialog },

	data() {
		return {
			compra: null,
			notificacoes: [],
			propostas: [],
			falhaNotificacoes: false,
			falhaPropostas: false,
			dialogPublicar: false,
			dialogCancelar: false,
			dialogApurar: false,
			dialogProposta: false,
			aguardandoFila: false,
			processando: false,
			enviandoProposta: false,
			motivoCancelamento: '',
			STATUS,
			modalidadeLabels: MODALIDADE_LABELS,
			criterioLabels: CRITERIO_JULGAMENTO_LABELS,
			tipoFornecedorLabels: TIPO_FORNECEDOR_LABELS,
			regras: {
				obrigatorio: (valor) => (valor !== null && valor !== undefined && valor !== '') || 'Campo obrigatório',
			},
		}
	},

	computed: {
		compraId() {
			return this.$route.params.id
		},

		avisoEdicaoBloqueada() {
			return this.$route.query.avisoEdicaoBloqueada === '1'
		},

		recebendoPropostas() {
			return [STATUS.PUBLICADA, STATUS.EM_JULGAMENTO].includes(this.compra.status)
		},

		podeCancelar() {
			return ![STATUS.HOMOLOGADA, STATUS.CANCELADA].includes(this.compra.status)
		},

		// Um fornecedor envia no máximo uma proposta por compra (regra da API).
		semProposta() {
			const jaEnviaram = this.propostas.map((proposta) => proposta.fornecedorId)
			return this.compra.fornecedoresConvidados.filter((fornecedor) => !jaEnviaram.includes(fornecedor.id))
		},

		podeRegistrarProposta() {
			return this.recebendoPropostas && !this.falhaPropostas && this.semProposta.length > 0
		},

		// Quem vence é a API que diz: a tela não compara propostas.
		propostaVencedora() {
			const vencedor = this.compra.fornecedorVencedor
			return vencedor ? this.propostas.find((proposta) => proposta.fornecedorId === vencedor.id) : undefined
		},

		tituloVencedor() {
			const titulos = {
				[CRITERIO.MENOR_PRECO]: 'Vencedor por menor preço',
				[CRITERIO.MAIOR_DESCONTO]: 'Vencedor por maior desconto',
			}
			return titulos[this.compra.criterioJulgamento] || 'Fornecedor vencedor'
		},

		mostrarValor() {
			return (
				this.compra.criterioJulgamento === CRITERIO.MENOR_PRECO ||
				this.propostas.some((proposta) => proposta.valorProposto != null)
			)
		},

		mostrarDesconto() {
			return (
				this.compra.criterioJulgamento === CRITERIO.MAIOR_DESCONTO ||
				this.propostas.some((proposta) => proposta.percentualDesconto != null)
			)
		},

		textoSemPropostas() {
			return this.compra.status === STATUS.RASCUNHO
				? 'As propostas chegam depois que a compra for publicada.'
				: 'Nenhuma proposta recebida até o momento.'
		},

		convidados() {
			return this.compra.fornecedoresConvidados.map((fornecedor) => ({
				...fornecedor,
				notificacao: this.situacaoNotificacao(fornecedor.id),
			}))
		},

		dados() {
			const { compra } = this
			return [
				{ rotulo: 'Abertura', valor: formatarData(compra.dataAbertura) },
				{ rotulo: 'Propostas até', valor: formatarData(compra.dataLimitePropostas) },
				{ rotulo: 'Unidade compradora', valor: compra.unidadeCompradora.nome },
				{ rotulo: 'Categoria', valor: compra.categoriaCompra.nome },
				{ rotulo: 'Justificativa', valor: compra.justificativa, largo: true },
			]
		},
	},

	watch: {
		compraId() {
			this.pararDeAguardarFila()
			this.compra = null
			this.notificacoes = []
			this.propostas = []
			return this.carregar()
		},
	},

	created() {
		// Com o return, o Vue captura a falha. Sem ele, a rejeição solta cobre a tela com o overlay do dev-server.
		return this.carregar()
	},

	beforeDestroy() {
		this.telaFechada = true
		this.pararDeAguardarFila()
	},

	methods: {
		formatarMoeda,
		formatarData,
		formatarNumero,

		formatarDias(dias) {
			return dias === 1 ? '1 dia' : `${dias} dias`
		},

		situacaoNotificacao(fornecedorId) {
			const notificacao = this.notificacoes.find((item) => item.fornecedorId === fornecedorId)
			if (notificacao && notificacao.status === STATUS_NOTIFICACAO.FALHA) {
				return {
					texto: `Falha em ${formatarDataHora(notificacao.dataEnvio)}`,
					icone: 'mdi-alert-circle',
					cor: 'red--text text--darken-3',
				}
			}
			if (notificacao) {
				return {
					texto: `Notificado em ${formatarDataHora(notificacao.dataEnvio)}`,
					icone: 'mdi-check',
					cor: 'green--text text--darken-3',
				}
			}
			if (this.compra.status === STATUS.RASCUNHO) {
				return { texto: 'Será notificado na publicação', cor: 'text--secondary' }
			}
			if (this.aguardandoFila) {
				return { texto: 'Aguardando a fila', icone: 'mdi-clock-outline', cor: 'deep-orange--text text--darken-4' }
			}
			if (this.falhaNotificacoes) {
				return { texto: 'Não foi possível carregar', icone: 'mdi-alert-circle', cor: 'red--text text--darken-3' }
			}
			return { texto: 'Sem notificação', cor: 'text--secondary' }
		},

		async carregar() {
			if (this.telaFechada) return

			const id = this.compraId
			// Durante a espera só ela grava notificações: a resposta daqui pode chegar depois e ser mais antiga.
			const filaAtualizando = this.aguardandoFila
			const [compra, notificacoes, propostas] = await Promise.allSettled([
				this.$store.dispatch('compraDireta/buscarPorId', id),
				this.$store.dispatch('compraDireta/listarNotificacoes', id),
				this.$store.dispatch('compraDireta/listarPropostas', id),
			])
			if (id !== this.compraId) return
			if (compra.status === 'rejected') throw compra.reason

			// Falha só nas listas não esconde a compra, mas também não pode parecer lista vazia.
			this.compra = compra.value
			this.falhaPropostas = propostas.status === 'rejected'
			if (!this.falhaPropostas) this.propostas = propostas.value
			if (filaAtualizando) return
			this.falhaNotificacoes = notificacoes.status === 'rejected'
			if (!this.falhaNotificacoes) this.notificacoes = notificacoes.value
		},

		aguardarFila() {
			this.pararDeAguardarFila()
			if (this.todosNotificados()) return

			this.aguardandoFila = true
			this.limiteFila = Date.now() + LIMITE_NOTIFICACOES_MS
			this.timerFila = setTimeout(this.buscarNotificacoes, INTERVALO_NOTIFICACOES_MS)
		},

		async buscarNotificacoes() {
			const timer = this.timerFila
			// Se a espera parou ou recomeçou durante a requisição, a resposta é de um ciclo antigo.
			const cicloAtual = () => this.aguardandoFila && this.timerFila === timer
			try {
				const notificacoes = await this.$store.dispatch('compraDireta/listarNotificacoes', this.compraId)
				if (!cicloAtual()) return
				this.notificacoes = notificacoes
				this.falhaNotificacoes = false
			} catch (erro) {
				// O interceptor do axios já mostrou o erro. Insistir repetiria o aviso a cada segundo.
				if (cicloAtual()) {
					this.falhaNotificacoes = true
					this.pararDeAguardarFila()
				}
				return
			}

			if (this.todosNotificados() || Date.now() >= this.limiteFila) {
				this.pararDeAguardarFila()
				return
			}
			this.timerFila = setTimeout(this.buscarNotificacoes, INTERVALO_NOTIFICACOES_MS)
		},

		pararDeAguardarFila() {
			clearTimeout(this.timerFila)
			this.timerFila = null
			this.aguardandoFila = false
		},

		todosNotificados() {
			return this.compra.fornecedoresConvidados.every((fornecedor) =>
				this.notificacoes.some((notificacao) => notificacao.fornecedorId === fornecedor.id)
			)
		},

		async confirmarPublicar() {
			// O teclado aciona o botão mesmo em loading: sem a trava, Enter repetido envia de novo.
			if (this.processando) return

			const id = this.compraId
			this.processando = true
			try {
				await this.$store.dispatch('compraDireta/publicar', id)
				this.dialogPublicar = false
				await this.carregar()
				// A pessoa pode ter saído da tela ou trocado de compra enquanto a API respondia.
				if (!this.telaFechada && id === this.compraId) this.aguardarFila()
			} finally {
				this.processando = false
			}
		},

		async confirmarApurar() {
			if (this.processando) return

			this.processando = true
			try {
				await this.$store.dispatch('compraDireta/apurarVencedor', this.compraId)
				this.dialogApurar = false
				this.pararDeAguardarFila()
				await this.carregar()
			} finally {
				this.processando = false
			}
		},

		async confirmarCancelar() {
			if (this.processando) return

			this.processando = true
			try {
				await this.$store.dispatch('compraDireta/cancelar', { id: this.compraId, motivo: this.motivoCancelamento })
				this.dialogCancelar = false
				this.pararDeAguardarFila()
				this.motivoCancelamento = ''
				await this.carregar()
			} finally {
				this.processando = false
			}
		},

		async enviarProposta(proposta) {
			this.enviandoProposta = true
			try {
				await this.$store.dispatch('compraDireta/registrarProposta', { id: this.compraId, proposta })
				this.dialogProposta = false
				await this.carregar()
			} finally {
				this.enviandoProposta = false
			}
		},
	},
}
</script>

<style scoped>
.voltar {
	margin-left: -16px;
}

.cabecalho {
	display: flex;
	flex-wrap: wrap;
	justify-content: space-between;
	align-items: flex-start;
	gap: 16px;
}

.cabecalho-texto {
	flex: 1 1 420px;
	min-width: 0;
	overflow-wrap: anywhere;
}

.acoes {
	display: flex;
	flex-wrap: wrap;
	gap: 12px;
}

.vencedor {
	display: flex;
	flex-wrap: wrap;
	align-items: center;
	gap: 20px;
}

.vencedor-nome {
	flex: 1 1 260px;
}

.destaque {
	font-size: 1.75rem;
	font-weight: 700;
	line-height: 1.2;
}

.vazio {
	padding: 28px;
	border: 1px dashed rgba(0, 0, 0, 0.26);
	border-radius: 8px;
	text-align: center;
}

.apoio {
	font-size: 0.875rem;
}

.convidados {
	list-style: none;
	padding: 0;
}

.convidado {
	padding: 12px 0;
	border-top: 1px solid rgba(0, 0, 0, 0.12);
	overflow-wrap: anywhere;
}

.icone-situacao.v-icon.v-icon {
	color: inherit;
}

.dados {
	display: grid;
	grid-template-columns: repeat(2, minmax(0, 1fr));
	gap: 14px 16px;
	overflow-wrap: anywhere;
}

.dado-largo {
	grid-column: 1 / -1;
}
</style>
