<template>
	<v-dialog :value="value" max-width="560" :persistent="enviando" @input="$emit('input', $event)">
		<v-card>
			<v-card-title class="font-weight-bold">Registrar proposta</v-card-title>
			<v-form ref="form" @submit.prevent="enviar">
				<v-card-text class="px-6 pt-2">
					<v-select
						v-model="form.fornecedorId"
						label="Fornecedor"
						:items="fornecedores"
						item-text="razaoSocial"
						item-value="id"
						:rules="[regras.obrigatorio]"
						required
						outlined
					/>
					<v-row>
						<v-col v-if="criterio === CRITERIO.MENOR_PRECO" cols="12" sm="6" class="py-0">
							<v-text-field
								v-model="form.valorProposto"
								type="number"
								min="0"
								step="0.01"
								label="Valor proposto"
								prefix="R$"
								:rules="[regras.obrigatorio]"
								required
								outlined
							/>
						</v-col>
						<v-col v-if="criterio === CRITERIO.MAIOR_DESCONTO" cols="12" sm="6" class="py-0">
							<v-text-field
								v-model="form.percentualDesconto"
								type="number"
								min="0"
								max="100"
								step="0.01"
								label="Percentual de desconto"
								suffix="%"
								:rules="[regras.obrigatorio]"
								required
								outlined
							/>
						</v-col>
						<v-col cols="12" sm="6" class="py-0">
							<v-text-field
								v-model.number="form.prazoEntregaDias"
								type="number"
								min="0"
								label="Prazo de entrega"
								suffix="dias"
								:rules="[regras.obrigatorio]"
								required
								outlined
							/>
						</v-col>
					</v-row>
				</v-card-text>
				<v-card-actions class="px-6 pb-4">
					<v-spacer />
					<v-btn text class="px-4" :disabled="enviando" @click="$emit('input', false)">Voltar</v-btn>
					<v-btn color="primary" depressed class="px-4" type="submit" :loading="enviando">Registrar proposta</v-btn>
				</v-card-actions>
			</v-form>
		</v-card>
	</v-dialog>
</template>

<script>
import { CRITERIO_JULGAMENTO as CRITERIO } from '@/core/constants/criterio-julgamento'

function formVazio() {
	return { fornecedorId: null, valorProposto: null, percentualDesconto: null, prazoEntregaDias: null }
}

export default {
	name: 'RegistrarPropostaDialog',

	props: {
		value: { type: Boolean, default: false },
		criterio: { type: String, required: true },
		fornecedores: { type: Array, required: true },
		enviando: { type: Boolean, default: false },
	},

	data() {
		return {
			CRITERIO,
			form: formVazio(),
			regras: {
				obrigatorio: (valor) => (valor !== null && valor !== undefined && valor !== '') || 'Campo obrigatório',
			},
		}
	},

	watch: {
		value(aberto) {
			if (!aberto) return
			this.form = formVazio()
			if (this.$refs.form) this.$refs.form.resetValidation()
		},
	},

	methods: {
		enviar() {
			// Enter envia o formulário mesmo com o botão em loading.
			if (this.enviando || !this.$refs.form.validate()) return

			// Number() aqui, e não v-model.number: no Chrome em português, digitar 10.05 virava 105.
			const proposta = {
				fornecedorId: this.form.fornecedorId,
				prazoEntregaDias: this.form.prazoEntregaDias,
			}
			if (this.criterio === CRITERIO.MENOR_PRECO) {
				proposta.valorProposto = Number(this.form.valorProposto)
			}
			if (this.criterio === CRITERIO.MAIOR_DESCONTO) {
				proposta.percentualDesconto = Number(this.form.percentualDesconto)
			}
			this.$emit('enviar', proposta)
		},
	},
}
</script>
