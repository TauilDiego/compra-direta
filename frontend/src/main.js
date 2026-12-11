import Vue from 'vue'
import Vuex from 'vuex'
// O Vuetify vem primeiro: o CSS dele entra antes do nosso, que assim prevalece sem !important.
import vuetify from './plugins/vuetify'
import './styles/app.css'
import App from './App.vue'
import router from './router'
import modules from './core/store'

Vue.use(Vuex)
Vue.config.productionTip = false

const store = new Vuex.Store({ modules })

new Vue({
	router,
	store,
	vuetify,
	render: (h) => h(App),
}).$mount('#app')
