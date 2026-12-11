<template>
	<v-sheet color="blue lighten-5" rounded="lg" class="pa-5">
		<ol class="linha-do-tempo" aria-label="Andamento da compra">
			<li v-for="(etapa, index) in etapas" :key="etapa.nome" class="etapa" :aria-current="etapa.atual ? 'step' : null">
				<v-avatar size="36" :color="etapa.feita ? etapa.cor : 'white'" class="marcador" :class="etapa.classeBorda">
					<v-icon v-if="etapa.feita" small dark>mdi-check</v-icon>
					<span v-else class="font-weight-bold" :class="etapa.atual ? 'primary--text' : 'text--secondary'">{{ index + 1 }}</span>
				</v-avatar>
				<span class="text-no-wrap">
					<span class="d-block font-weight-bold" :class="etapa.feita || etapa.atual ? 'text--primary' : 'text--secondary'">
						{{ etapa.nome }}
					</span>
					<span class="detalhe text--secondary">{{ etapa.detalhe }}</span>
				</span>
				<span v-if="index < etapas.length - 1" class="trilho" :class="etapa.feita ? 'primary' : 'blue lighten-3'" />
			</li>
		</ol>
	</v-sheet>
</template>

<script>
import { STATUS_COMPRA_DIRETA as STATUS, STATUS_COMPRA_DIRETA_LABELS } from '@/core/constants/status-compra-direta'
import { formatarData } from '@/core/utils/formatadores'

export default {
	name: 'LinhaDoTempo',

	props: {
		compra: { type: Object, required: true },
	},

	computed: {
		etapas() {
			const { status, dataAbertura, dataLimitePropostas, dataHomologacao } = this.compra
			const rascunho = status === STATUS.RASCUNHO
			const homologada = status === STATUS.HOMOLOGADA
			const recebendo = [STATUS.PUBLICADA, STATUS.EM_JULGAMENTO].includes(status)

			return [
				this.etapa(STATUS.RASCUNHO, `abertura em ${formatarData(dataAbertura)}`, !rascunho, rascunho),
				this.etapa(
					status === STATUS.EM_JULGAMENTO ? STATUS.EM_JULGAMENTO : STATUS.PUBLICADA,
					rascunho ? 'ainda não publicada' : `propostas até ${formatarData(dataLimitePropostas)}`,
					homologada,
					recebendo
				),
				this.etapa(
					STATUS.HOMOLOGADA,
					homologada ? `em ${formatarData(dataHomologacao)}` : 'vencedor a apurar',
					homologada,
					false
				),
			]
		},
	},

	methods: {
		etapa(status, detalhe, feita, atual) {
			return {
				nome: STATUS_COMPRA_DIRETA_LABELS[status],
				detalhe,
				feita,
				atual,
				cor: status === STATUS.HOMOLOGADA ? 'green darken-3' : 'primary',
				classeBorda: { 'marcador--atual primary--text': atual, 'marcador--pendente grey--text': !feita && !atual },
			}
		},
	},
}
</script>

<style scoped>
.linha-do-tempo {
	display: flex;
	flex-wrap: wrap;
	gap: 16px;
	list-style: none;
	padding: 0;
}

.etapa {
	display: flex;
	flex: 1 1 auto;
	align-items: center;
	gap: 14px;
}

.etapa:last-child {
	flex: 0 1 auto;
}

.marcador--atual,
.marcador--pendente {
	box-shadow: inset 0 0 0 2px currentColor;
}

.detalhe {
	font-size: 0.875rem;
}

.trilho {
	flex: 1;
	height: 3px;
	min-width: 16px;
	border-radius: 2px;
}

@media (max-width: 720px) {
	.linha-do-tempo {
		flex-direction: column;
	}

	.trilho {
		display: none;
	}
}
</style>
