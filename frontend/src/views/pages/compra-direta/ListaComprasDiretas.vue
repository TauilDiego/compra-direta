<template>
	<div>
		<div class="d-flex flex-wrap justify-space-between align-center mb-6">
			<h1 class="titulo-pagina">Compras diretas</h1>
			<v-btn color="primary" depressed large to="/compras-diretas/novo">
				<v-icon left>mdi-plus</v-icon>
				Nova compra
			</v-btn>
		</div>

		<v-item-group v-model="filtro" mandatory class="filtros mb-6" role="group" aria-label="Filtrar por situação">
			<v-item v-for="opcao in filtros" :key="opcao.valor" v-slot="{ active, toggle }" :value="opcao.valor">
				<button
					type="button"
					class="filtro"
					:class="active ? 'primary white--text' : 'blue lighten-5 blue--text text--darken-4'"
					:aria-pressed="String(active)"
					@click="toggle"
				>
					<span class="filtro-total">{{ opcao.total }}</span>
					<span class="filtro-nome">{{ opcao.nome }}</span>
				</button>
			</v-item>
		</v-item-group>

		<v-text-field
			v-model="busca"
			type="search"
			prepend-inner-icon="mdi-magnify"
			placeholder="Buscar por número ou objeto"
			aria-label="Buscar compra"
			class="busca mb-2"
			outlined
			dense
			clearable
			hide-details
		/>

		<v-data-table
			:headers="headers"
			:items="itensFiltrados"
			:loading="carregando"
			:page.sync="pagina"
			no-data-text="Nenhuma compra encontrada com esse filtro."
			item-key="id"
		>
			<template #item.objeto="{ item }">
				<router-link :to="`/compras-diretas/${item.id}`" class="compra d-block py-3">
					<span class="d-block font-weight-bold text--primary">{{ item.objeto }}</span>
					<span class="font-weight-medium">{{ item.numero }}</span>
				</router-link>
			</template>
			<template #item.criterioJulgamento="{ item }">
				<span class="d-block">{{ criterioLabels[item.criterioJulgamento] }}</span>
				<span class="text--secondary">{{ modalidadeLabels[item.modalidade] }}</span>
			</template>
			<template #item.valorEstimadoTotal="{ item }">
				<span class="text-no-wrap">{{ formatarMoeda(item.valorEstimadoTotal) }}</span>
			</template>
			<template #item.dataLimitePropostas="{ item }">
				{{ formatarData(item.dataLimitePropostas) }}
			</template>
			<template #item.status="{ item }">
				<EtiquetaCor :cor="statusCores[item.status]">{{ statusLabels[item.status] }}</EtiquetaCor>
			</template>
			<template #item.acoes="{ item }">
				<v-btn
					v-if="item.status === STATUS.RASCUNHO"
					icon
					:to="`/compras-diretas/${item.id}/editar`"
					title="Editar"
					:aria-label="`Editar ${item.numero}`"
				>
					<v-icon small>mdi-pencil</v-icon>
				</v-btn>
			</template>
		</v-data-table>
	</div>
</template>

<script>
import EtiquetaCor from '@/views/components/EtiquetaCor.vue'
import { MODALIDADE_LABELS } from '@/core/constants/modalidade'
import { CRITERIO_JULGAMENTO_LABELS } from '@/core/constants/criterio-julgamento'
import { STATUS_COMPRA_DIRETA as STATUS, STATUS_COMPRA_DIRETA_LABELS, STATUS_COMPRA_DIRETA_CORES } from '@/core/constants/status-compra-direta'
import { formatarMoeda, formatarData } from '@/core/utils/formatadores'

const TODAS = 'TODAS'

// "manutencao" encontra "Manutenção".
function normalizar(texto) {
	return texto.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase()
}

export default {
	name: 'ListaComprasDiretas',

	components: { EtiquetaCor },

	data() {
		return {
			carregando: false,
			filtro: TODAS,
			busca: '',
			pagina: 1,
			STATUS,
			modalidadeLabels: MODALIDADE_LABELS,
			criterioLabels: CRITERIO_JULGAMENTO_LABELS,
			statusLabels: STATUS_COMPRA_DIRETA_LABELS,
			statusCores: STATUS_COMPRA_DIRETA_CORES,
			headers: [
				{ text: 'Compra', value: 'objeto', width: '38%' },
				{ text: 'Critério e modalidade', value: 'criterioJulgamento' },
				{ text: 'Valor estimado', value: 'valorEstimadoTotal', align: 'end' },
				{ text: 'Prazo', value: 'dataLimitePropostas' },
				{ text: 'Situação', value: 'status' },
				{ text: '', value: 'acoes', sortable: false, align: 'end', width: 56 },
			],
		}
	},

	computed: {
		// Mais recente primeiro. A API devolve todas as compras, sem paginação: a contagem dos filtros é exata.
		itens() {
			return [...this.$store.state.compraDireta.lista].sort((a, b) => b.id - a.id)
		},

		filtros() {
			const porStatus = Object.values(STATUS).map((status) => ({
				valor: status,
				nome: this.statusLabels[status],
				total: this.itens.filter((item) => item.status === status).length,
			}))
			return [
				{ valor: TODAS, nome: 'Todas', total: this.itens.length },
				// Nenhum fluxo leva a EM_JULGAMENTO hoje: o filtro só aparece se houver compra nele.
				...porStatus.filter((opcao) => opcao.valor !== STATUS.EM_JULGAMENTO || opcao.total > 0),
			]
		},

		itensFiltrados() {
			const texto = normalizar(this.busca || '').trim()
			return this.itens.filter(
				(item) =>
					(this.filtro === TODAS || item.status === this.filtro) &&
					normalizar(`${item.numero} ${item.objeto}`).includes(texto)
			)
		},
	},

	watch: {
		filtro() {
			this.pagina = 1
		},

		busca() {
			this.pagina = 1
		},
	},

	created() {
		// Com o return, o Vue captura a falha. Sem ele, a rejeição solta cobre a tela com o overlay do dev-server.
		return this.carregar()
	},

	methods: {
		formatarMoeda,
		formatarData,

		async carregar() {
			this.carregando = true
			try {
				await this.$store.dispatch('compraDireta/listar')
			} finally {
				this.carregando = false
			}
		},
	},
}
</script>

<style scoped>
.filtros {
	display: grid;
	grid-template-columns: repeat(auto-fit, minmax(130px, 1fr));
	gap: 12px;
}

.filtro {
	padding: 14px 18px;
	border-radius: 10px;
	text-align: left;
}

.filtro:focus-visible {
	outline: 2px solid rgba(0, 0, 0, 0.87);
	outline-offset: 2px;
}

.filtro-total {
	display: block;
	font-size: 2rem;
	font-weight: 700;
	line-height: 1.1;
}

.filtro-nome {
	font-weight: 500;
}

.busca {
	max-width: 420px;
}

.compra {
	text-decoration: none;
}

.compra:hover {
	text-decoration: underline;
}
</style>
