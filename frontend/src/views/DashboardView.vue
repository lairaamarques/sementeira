<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { Bar } from 'vue-chartjs'
import { Chart as ChartJS, BarElement, CategoryScale, LinearScale, Tooltip } from 'chart.js'
import { indicadoresApi, especiesApi, mensagemDeErro } from '@/services/api'
import { numero, moeda, moedaCompacta, data, dataIso } from '@/utils/formato'
import { sessao } from '@/services/sessao'

ChartJS.register(BarElement, CategoryScale, LinearScale, Tooltip)

const indicadores = ref(null)
const especies = ref([])
const especieFiltro = ref('')

const PERIODOS = {
  mes: { rotulo: 'Este mês', calcular: (h) => [new Date(h.getFullYear(), h.getMonth(), 1), h] },
  trinta: { rotulo: 'Últimos 30 dias', calcular: (h) => [new Date(h.getFullYear(), h.getMonth(), h.getDate() - 29), h] },
  ano: { rotulo: 'Este ano', calcular: (h) => [new Date(h.getFullYear(), 0, 1), h] },
}
const periodoAtivo = ref('mes')
const [inicioPadrao, fimPadrao] = PERIODOS.mes.calcular(new Date())
const inicio = ref(dataIso(inicioPadrao))
const fim = ref(dataIso(fimPadrao))
const periodoInvalido = computed(() => inicio.value && fim.value && inicio.value > fim.value)

function escolherPeriodo(id) {
  const [de, ate] = PERIODOS[id].calcular(new Date())
  inicio.value = dataIso(de)
  fim.value = dataIso(ate)
  periodoAtivo.value = id
}

function periodoManual() {
  periodoAtivo.value = ''
}
const carregando = ref(true)
const erro = ref('')

const CORES = { Sementes: '#4a8c64', Mudas: '#e07b3a', 'Óleo': '#e07b3a', Frutos: '#7ab896' }
const corDe = (tipo) => CORES[tipo] || '#2d5a40'

async function carregar() {
  carregando.value = true
  erro.value = ''
  try {
    indicadores.value = await indicadoresApi.buscar(especieFiltro.value, inicio.value, fim.value)
  } catch (e) {
    erro.value = mensagemDeErro(e)
  } finally {
    carregando.value = false
  }
}

onMounted(async () => {
  especiesApi.listar().then(l => (especies.value = l)).catch(() => {})
  await carregar()
})
watch([especieFiltro, inicio, fim], () => {
  if (!periodoInvalido.value) carregar()
})

const contaEcoSemente = computed(() => !!sessao.dados?.usuario?.contaEcoSemente)

const semDados = computed(() => indicadores.value && indicadores.value.estoquePorEspecie.length === 0)

const dadosGrafico = computed(() => {
  const itens = indicadores.value?.estoquePorEspecie ?? []
  return {
    labels: itens.map(i => `${i.especie} (${i.unidade})`),
    datasets: [{
      data: itens.map(i => Number(i.saldo)),
      backgroundColor: itens.map(i => corDe(i.tipoRecurso)),
      borderRadius: 6,
      maxBarThickness: 56,
    }],
  }
})

const semMatrizes = computed(() => (indicadores.value?.matrizesPorEspecie ?? []).length === 0)

const dadosMatrizes = computed(() => {
  const itens = indicadores.value?.matrizesPorEspecie ?? []
  return {
    labels: itens.map(i => i.especie),
    datasets: [{
      data: itens.map(i => Number(i.quantidade)),
      backgroundColor: '#2d5a40',
      borderRadius: 6,
      maxBarThickness: 56,
    }],
  }
})

const opcoesMatrizes = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: { display: false },
    tooltip: { callbacks: { label: (c) => ` ${numero(c.raw)} ${c.raw === 1 ? 'matriz' : 'matrizes'}` } },
  },
  scales: {
    x: { grid: { display: false }, ticks: { color: '#7a9b8a', font: { family: 'Sora', size: 11 } } },
    y: { beginAtZero: true, grid: { color: '#eef2f0' }, ticks: { precision: 0, color: '#9ab8a8', font: { family: 'JetBrains Mono', size: 10 } } },
  },
}

const semVendasNoPeriodo = computed(() => indicadores.value && indicadores.value.vendasPeriodo === 0)

const dadosFaturamento = computed(() => {
  const pontos = indicadores.value?.faturamentoNoPeriodo ?? []
  return {
    labels: pontos.map(p => p.rotulo),
    datasets: [{
      data: pontos.map(p => Number(p.valor)),
      backgroundColor: '#e07b3a',
      borderRadius: 4,
      maxBarThickness: 40,
    }],
  }
})

const opcoesFaturamento = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: { display: false },
    tooltip: { callbacks: { label: (c) => ` ${moeda(c.raw)}` } },
  },
  scales: {
    x: { grid: { display: false }, ticks: { color: '#7a9b8a', font: { family: 'Sora', size: 10 }, maxRotation: 0, autoSkip: true } },
    y: { beginAtZero: true, grid: { color: '#eef2f0' }, ticks: { color: '#9ab8a8', font: { family: 'JetBrains Mono', size: 10 }, callback: (v) => moedaCompacta(v) } },
  },
}

const opcoesGrafico = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: {
    legend: { display: false },
    tooltip: { callbacks: { label: (c) => ` ${numero(c.raw)}` } },
  },
  scales: {
    x: { grid: { display: false }, ticks: { color: '#7a9b8a', font: { family: 'Sora', size: 11 } } },
    y: { beginAtZero: true, grid: { color: '#eef2f0' }, ticks: { color: '#9ab8a8', font: { family: 'JetBrains Mono', size: 10 } } },
  },
}
</script>

<template>
  <div>
    <div class="filtro filtro-painel">
      <div class="filtro-campo">
        <label for="filtro-especie">Espécie</label>
        <select id="filtro-especie" v-model="especieFiltro" class="ui-select">
          <option value="">Todas as espécies</option>
          <option v-for="e in especies" :key="e.id" :value="e.id">{{ e.nomePopular }}</option>
        </select>
      </div>
      <div class="filtro-campo">
        <label for="filtro-inicio">De</label>
        <input id="filtro-inicio" v-model="inicio" type="date" class="ui-input" :max="fim" required @input="periodoManual">
      </div>
      <div class="filtro-campo">
        <label for="filtro-fim">Até</label>
        <input id="filtro-fim" v-model="fim" type="date" class="ui-input" :min="inicio" required @input="periodoManual">
      </div>
      <div class="filtro-atalhos" role="group" aria-label="Períodos rápidos">
        <button v-for="(p, id) in PERIODOS" :key="id" type="button" class="btn btn-sm"
                :class="periodoAtivo === id ? 'btn-primary' : 'btn-ghost'" @click="escolherPeriodo(id)">{{ p.rotulo }}</button>
      </div>
    </div>
    <div v-if="periodoInvalido" class="aviso-inline">A data inicial deve ser anterior ou igual à data final.</div>

    <div v-if="erro" class="aviso-inline">{{ erro }}</div>
    <div v-else-if="carregando && !indicadores" class="carregando">Carregando indicadores…</div>

    <template v-else-if="indicadores">
      <div class="kpi-grid">
        <div class="kpi-card">
          <div class="kpi-value mono">{{ contaEcoSemente ? numero(indicadores.matrizesMapeadas) : '—' }}</div>
          <div class="kpi-label">Matrizes Mapeadas</div>
          <div class="kpi-desc">{{ contaEcoSemente ? 'Árvores sementeiras sincronizadas do app' : 'Disponível para contas do app EcoSemente' }}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-value mono">{{ numero(indicadores.sacasEmEstoque) }}</div>
          <div class="kpi-label">Estoque de Sementes</div>
          <div class="kpi-desc">Sacas prontas para escoamento</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-value mono">{{ numero(indicadores.mudasNoViveiro) }}</div>
          <div class="kpi-label">Mudas no Viveiro</div>
          <div class="kpi-desc">Unidades disponíveis em estoque</div>
        </div>
        <div class="kpi-card accent-card">
          <div class="kpi-value mono" style="color:var(--earth-mid)">{{ moedaCompacta(indicadores.faturamentoEstimado) }}</div>
          <div class="kpi-label">Faturamento Estimado</div>
          <div class="kpi-desc">
            Inventário × valor de mercado
          </div>
        </div>
      </div>

      <div class="two-col">
        <div class="card">
          <div class="card-header">
            <div class="card-title">
              Estoque por Espécie
            </div>
            <span style="font-size:11px;color:var(--text-3);">Saldo atual</span>
          </div>
          <div v-if="semDados" class="vazio">
            Nenhum estoque registrado{{ especieFiltro ? ' para esta espécie' : '' }}.<br>
            Lance entradas na aba <strong>Estoque de Recursos</strong> ou sincronize com o aplicativo de campo.
          </div>
          <div v-else class="chart-wrap">
            <div class="chart-box">
              <Bar :data="dadosGrafico" :options="opcoesGrafico" />
            </div>
          </div>
        </div>

        <div class="card">
          <div class="card-header">
            <div class="card-title">
              Indicadores de Mercado
            </div>
          </div>
          <div class="card-body">
            <div v-if="indicadores.alertas.length === 0" class="vazio">Sem indicadores no momento.</div>
            <div v-else class="alert-list">
              <div v-for="(a, i) in indicadores.alertas" :key="i" class="alert-item" :class="a.tipo">
                <div class="alert-item-text">
                  <h4>{{ a.titulo }}</h4>
                  <p>{{ a.mensagem }}</p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div v-if="contaEcoSemente" class="card full-col">
        <div class="card-header">
          <div class="card-title">
            Matrizes Mapeadas por Espécie
          </div>
          <span style="font-size:11px;color:var(--text-3);">Árvores sementeiras sincronizadas do app</span>
        </div>
        <div v-if="semMatrizes" class="vazio">
          Nenhuma matriz sincronizada{{ especieFiltro ? ' para esta espécie' : '' }}.<br>
          Cadastre matrizes no aplicativo EcoSemente e sincronize quando houver internet.
        </div>
        <div v-else class="chart-wrap">
          <div class="chart-box">
            <Bar :data="dadosMatrizes" :options="opcoesMatrizes" />
          </div>
        </div>
      </div>

      <div class="card full-col">
        <div class="card-header">
          <div class="card-title">
            Faturamento no Período
          </div>
          <span style="font-size:11px;color:var(--text-3);">{{ data(indicadores.periodoInicio + 'T12:00') }} a {{ data(indicadores.periodoFim + 'T12:00') }}</span>
        </div>
        <div v-if="semVendasNoPeriodo" class="vazio">
          Nenhuma venda concluída neste período{{ especieFiltro ? ' para esta espécie' : '' }}.<br>
          Escolha outro período ou sincronize com o aplicativo de campo para trazer novos registros.
        </div>
        <div v-else class="chart-wrap">
          <div class="chart-box">
            <Bar :data="dadosFaturamento" :options="opcoesFaturamento" />
          </div>
        </div>
      </div>

      <div class="kpi-grid" style="grid-template-columns: repeat(3, 1fr);">
        <div class="kpi-card accent-card">
          <div class="kpi-value mono" style="color:var(--earth-mid)">{{ moeda(indicadores.faturamentoPeriodo) }}</div>
          <div class="kpi-label">Faturamento no Período</div>
          <div class="kpi-desc">Vendas concluídas entre as datas escolhidas</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-value mono">{{ numero(indicadores.vendasPeriodo) }}</div>
          <div class="kpi-label">Vendas no Período</div>
          <div class="kpi-desc">Total geral já faturado: {{ moeda(indicadores.faturamentoRealizado) }}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-value mono">{{ numero(indicadores.pedidosPendentes) }}</div>
          <div class="kpi-label">Pedidos Online Pendentes</div>
          <div class="kpi-desc">Aguardando aprovação no Livro de Vendas</div>
        </div>
      </div>
    </template>
  </div>
</template>
