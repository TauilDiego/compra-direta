<template>
	<v-app>
		<v-navigation-drawer app permanent dark color="primary" width="240" :mini-variant="$vuetify.breakpoint.smAndDown">
			<v-list-item class="my-3" :class="{ 'px-2': $vuetify.breakpoint.smAndDown }">
				<v-list-item-avatar tile size="40" class="mr-3">
					<v-img src="/logo.svg" alt="" />
				</v-list-item-avatar>
				<v-list-item-title class="marca">Compra Direta</v-list-item-title>
			</v-list-item>

			<v-list nav class="menu">
				<v-list-item
					v-for="item in menu"
					:key="item.rota"
					:to="item.rota"
					:title="item.titulo"
					active-class="primary darken-2"
				>
					<v-list-item-icon class="mr-4">
						<v-icon>{{ item.icone }}</v-icon>
					</v-list-item-icon>
					<v-list-item-title class="item-menu">{{ item.titulo }}</v-list-item-title>
				</v-list-item>
			</v-list>
		</v-navigation-drawer>

		<v-main>
			<v-container fluid class="conteudo pa-4 pa-md-8">
				<router-view />
			</v-container>
		</v-main>

		<!-- A chave muda a cada erro: sem isso, um aviso novo herda o tempo que restava do anterior. -->
		<v-snackbar :key="snackbar.id" v-model="snackbar.show" :color="snackbar.color" timeout="6000">
			{{ snackbar.text }}
			<template #action="{ attrs }">
				<v-btn text v-bind="attrs" @click="snackbar.show = false">Fechar</v-btn>
			</template>
		</v-snackbar>
	</v-app>
</template>

<script>
import eventBus from '@/core/utils/eventBus'

export default {
	name: 'App',

	data() {
		return {
			menu: [
				{ titulo: 'Compras diretas', icone: 'mdi-file-document-outline', rota: '/compras-diretas' },
				{ titulo: 'Fornecedores', icone: 'mdi-domain', rota: '/fornecedores' },
			],
			snackbar: {
				id: 0,
				show: false,
				text: '',
				color: 'error',
			},
		}
	},

	created() {
		eventBus.$on('api-error', this.exibirErro)
	},

	beforeDestroy() {
		eventBus.$off('api-error', this.exibirErro)
	},

	methods: {
		exibirErro(mensagem) {
			this.snackbar = { id: this.snackbar.id + 1, show: true, text: mensagem, color: 'error' }
		},
	},
}
</script>

<style scoped>
.conteudo {
	max-width: 1320px;
}

.marca {
	font-size: 1.125rem;
	font-weight: 700;
}

.item-menu {
	font-size: 1rem;
	font-weight: 500;
}

/* O item ativo já tem fundo próprio: o véu branco do Vuetify por cima tiraria o contraste do texto. */
.menu .v-list-item.v-list-item--active::before {
	opacity: 0;
}
</style>
