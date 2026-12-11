<template>
	<v-chip small :color="cores.fundo" :text-color="cores.texto" class="font-weight-bold">
		<slot />
	</v-chip>
</template>

<script>
// Fundo claro com letra escura: branco sobre verde, cinza ou laranja fica difícil de ler.
const CORES = {
	grey: { fundo: 'grey lighten-3', texto: 'grey darken-3' },
	blue: { fundo: 'blue lighten-5', texto: 'blue darken-4' },
	orange: { fundo: 'orange lighten-5', texto: 'deep-orange darken-4' },
	green: { fundo: 'green lighten-5', texto: 'green darken-4' },
	red: { fundo: 'red lighten-5', texto: 'red darken-4' },
}

export default {
	name: 'EtiquetaCor',

	props: {
		cor: { type: String, default: 'grey' },
	},

	computed: {
		cores() {
			return CORES[this.cor] || CORES.grey
		},
	},
}
</script>
