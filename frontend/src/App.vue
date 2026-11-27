<script setup>
import { ref, computed, watch } from 'vue'
import LoginView from './views/LoginView.vue'
import { authApi } from './services/api'
import { sessao, autenticado, atualizarUsuario, encerrarSessao } from './services/sessao'
import DashboardView from './views/DashboardView.vue'
import CatalogoView from './views/CatalogoView.vue'
import EstoqueView from './views/EstoqueView.vue'
import VendasView from './views/VendasView.vue'
import VitrineView from './views/VitrineView.vue'
import { toasts } from './services/toast'
import SyncChip from './components/SyncChip.vue'
import ModalTrocarSenha from './components/ModalTrocarSenha.vue'
import logo from './assets/logo-sementeira-320.png'

const abas = {
  dashboard: { menu: 'Painel de Negócios', title: 'Painel de Inteligência de Negócios', sub: 'Visão geral de KPIs e métricas operacionais', componente: DashboardView },
  catalogo: { menu: 'Catálogo de Espécies', title: 'Catálogo de Espécies Nativas', sub: 'Registro e gestão de variedades botânicas', componente: CatalogoView },
  estoque: { menu: 'Estoque de Recursos', title: 'Movimentação de Estoque', sub: 'Controle de insumos e inventário', componente: EstoqueView },
  vendas: { menu: 'Livro de Vendas', title: 'Livro de Vendas', sub: 'Registro e histórico de comercialização', componente: VendasView },
}

const lerVitrine = () => window.location.hash.match(/^#\/vitrine\/([A-Za-z0-9]{1,16})$/)?.[1] ?? null
const codigoVitrine = ref(lerVitrine())
window.addEventListener('hashchange', () => { codigoVitrine.value = lerVitrine() })

const viewAtual = ref('dashboard')
const abaAtual = computed(() => abas[viewAtual.value])

const usuario = computed(() => sessao.dados?.usuario)
const iniciais = computed(() => (usuario.value?.nome ?? '')
  .split(/\s+/).filter(Boolean).map(p => p[0]).slice(0, 2).join('').toUpperCase())

watch(autenticado, (logado) => {
  if (logado) {
    viewAtual.value = 'dashboard'
    authApi.eu().then(atualizarUsuario).catch(() => {})
  }
}, { immediate: true })

const trocandoSenha = ref(false)

function sair() {
  trocandoSenha.value = false
  encerrarSessao()
}
</script>

<template>
  <VitrineView v-if="codigoVitrine" :codigo="codigoVitrine" :key="codigoVitrine" />
  <LoginView v-else-if="!autenticado" />
  <div v-else class="app">
    <aside class="sidebar">
      <div class="sidebar-top">
        <div class="brand">
          <img :src="logo" alt="" class="brand-logo">
          <div class="brand-text">
            <div class="brand-name">Sementeira</div>
          </div>
        </div>
        <div class="nav-label">Módulos</div>
        <ul class="nav-list">
          <li v-for="(aba, id) in abas" :key="id" class="nav-item" :class="{ active: viewAtual === id }">
            <a href="#" @click.prevent="viewAtual = id">{{ aba.menu }}</a>
          </li>
        </ul>
      </div>

      <div class="sidebar-footer">
        <div class="user-row">
          <div class="user-ava">{{ iniciais }}</div>
          <div class="user-info">
            <div class="user-info-name">{{ usuario?.nome }}</div>
            <div class="user-info-sub">{{ usuario?.cargo || usuario?.email }}</div>
          </div>
          <button type="button" class="btn-sair" title="Sair do sistema" @click="sair">Sair</button>
        </div>
        <button type="button" class="btn-trocar-senha" @click="trocandoSenha = true">Trocar senha</button>
      </div>
    </aside>

    <div class="main">
      <header class="header">
        <div class="header-left">
          <h1>{{ abaAtual.title }}</h1>
          <p>{{ abaAtual.sub }}</p>
        </div>
        <div class="header-right">
          <SyncChip />
        </div>
      </header>

      <div class="content-body">
        <component :is="abaAtual.componente" :key="viewAtual" class="view-panel active" />
      </div>
    </div>

    <ModalTrocarSenha v-if="trocandoSenha" @fechar="trocandoSenha = false" />

    <div class="toasts" aria-live="polite">
      <div v-for="t in toasts" :key="t.id" class="toast" :class="t.tipo">{{ t.mensagem }}</div>
    </div>
  </div>
</template>
