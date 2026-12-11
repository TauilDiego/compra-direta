<template>
	<div>
		<h1 class="titulo-pagina mb-6">Fornecedores</h1>

		<v-data-table :headers="headers" :items="itens" :loading="carregando" item-key="id">
			<template #item.tipoFornecedor="{ item }">
				{{ tipoFornecedorLabels[item.tipoFornecedor] }}
			</template>
			<template #item.ativo="{ item }">
				<EtiquetaCor :cor="item.ativo ? 'green' : 'red'">{{ item.ativo ? 'Sim' : 'Não' }}</EtiquetaCor>
			</template>
		</v-data-table>
	</div>
</template>

<script>
import EtiquetaCor from '@/views/components/EtiquetaCor.vue'
import { TIPO_FORNECEDOR_LABELS } from '@/core/constants/tipo-fornecedor'

export default {
	name: 'ListaFornecedores',

	components: { EtiquetaCor },

	data() {
		return {
			carregando: false,
			tipoFornecedorLabels: TIPO_FORNECEDOR_LABELS,
			headers: [
				{ text: 'Razão social', value: 'razaoSocial', cellClass: 'py-3' },
				{ text: 'CPF/CNPJ', value: 'cpfCnpj', cellClass: 'text-no-wrap' },
				{ text: 'Tipo', value: 'tipoFornecedor', cellClass: 'py-3' },
				{ text: 'E-mail', value: 'email' },
				{ text: 'Telefone', value: 'telefone', cellClass: 'text-no-wrap' },
				{ text: 'Ativo', value: 'ativo', class: 'text-no-wrap' },
			],
		}
	},

	computed: {
		itens() {
			return this.$store.state.fornecedor.lista
		},
	},

	created() {
		// Com o return, o Vue captura a falha. Sem ele, a rejeição solta cobre a tela com o overlay do dev-server.
		return this.carregar()
	},

	methods: {
		async carregar() {
			this.carregando = true
			try {
				await this.$store.dispatch('fornecedor/listar')
			} finally {
				this.carregando = false
			}
		},
	},
}
</script>
