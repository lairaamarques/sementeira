<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { estoqueApi, vendasApi, mensagemDeErro } from '@/services/api'
import { mostrarToast } from '@/services/toast'
import { numero, moeda, data, dataHora, nomeProduto, rotuloLote, disponivel } from '@/utils/formato'
import ModalConfirmacao from '@/components/ModalConfirmacao.vue'
import ReciboVenda from '@/components/ReciboVenda.vue'

const lotes = ref([])
const vendas = ref([])
const carregando = ref(true)
const salvando = ref(false)
const paraCancelar = ref(null)
const paraRecusar = ref(null)
const paraAprovar = ref(null)
const valorAprovado = ref(null)
const aprovando = ref(false)
const recibo = ref(null)
const codigoVitrine = ref('')

const vendaVazia = () => ({ estoqueId: '', quantidade: null, valorTotal: null, comprador: '' })
const venda = reactive(vendaVazia())

const lotesComSaldo = computed(() => lotes.value.filter(l => disponivel(l) > 0))
const loteSelecionado = computed(() => lotes.value.find(l => l.id === venda.estoqueId))

const saldoInsuficiente = computed(() =>
  loteSelecionado.value && venda.quantidade > 0 && venda.quantidade > disponivel(loteSelecionado.value))

const valorSugerido = computed(() => {
  const vm = loteSelecionado.value?.especie.valorMercado
  return vm != null && venda.quantidade > 0 ? vm * venda.quantidade : null
})

const pendentes = computed(() => vendas.value.filter(v => v.status === 'Pendente'))
const historico = computed(() => vendas.value.filter(v => v.status !== 'Pendente'))

const linkVitrine = computed(() =>
  codigoVitrine.value ? `${window.location.origin}${window.location.pathname}#/vitrine/${codigoVitrine.value}` : '')

const CLASSE_STATUS = { 'Concluído': 'badge-success', Pendente: 'badge-pending', Recusado: 'badge-muted', Cancelado: 'badge-muted' }

async function carregar() {
  try {
    const [lts, vds] = await Promise.all([estoqueApi.listar(), vendasApi.listar()])
    lotes.value = lts
    vendas.value = vds
  } catch (e) {
    mostrarToast(mensagemDeErro(e), 'erro')
  } finally {
    carregando.value = false
  }
}

onMounted(() => {
  carregar()
  vendasApi.linkVitrine().then(r => (codigoVitrine.value = r.codigo)).catch(() => {})
})

async function copiarLink() {
  try {
    await navigator.clipboard.writeText(linkVitrine.value)
    mostrarToast('Link da vitrine copiado.')
  } catch {
    mostrarToast('Não foi possível copiar. Selecione o link e copie manualmente.', 'erro')
  }
}

async function concluir() {
  if (saldoInsuficiente.value) return
  salvando.value = true
  try {
    await vendasApi.registrar(venda)
    Object.assign(venda, vendaVazia())
    mostrarToast('Venda registrada com sucesso!', 'destaque')
    await carregar()
  } catch (e) {
    mostrarToast(mensagemDeErro(e), 'erro')
  } finally {
    salvando.value = false
  }
}

function abrirAprovacao(v) {
  paraAprovar.value = v
  valorAprovado.value = Number(v.valorTotal)
}

async function confirmarAprovacao() {
  const v = paraAprovar.value
  aprovando.value = true
  try {
    const aprovada = await vendasApi.aprovar(v.id, valorAprovado.value)
    paraAprovar.value = null
    mostrarToast('Pedido aprovado. A venda entrou no faturamento.', 'destaque')
    await carregar()
    recibo.value = vendas.value.find(x => x.id === aprovada.id) ?? null
  } catch (e) {
    mostrarToast(mensagemDeErro(e), 'erro')
    await carregar()
  } finally {
    aprovando.value = false
  }
}

async function confirmarRecusa() {
  const v = paraRecusar.value
  paraRecusar.value = null
  try {
    await vendasApi.recusar(v.id)
    mostrarToast('Pedido recusado. O lote foi liberado.')
    await carregar()
  } catch (e) {
    mostrarToast(mensagemDeErro(e), 'erro')
  }
}

async function confirmarCancelamento() {
  const v = paraCancelar.value
  paraCancelar.value = null
  try {
    await vendasApi.cancelar(v.id)
    mostrarToast('Venda cancelada. Quantidade devolvida ao estoque.')
    await carregar()
  } catch (e) {
    mostrarToast(mensagemDeErro(e), 'erro')
  }
}
</script>

<template>
  <div>
    <div class="card full-col">
      <div class="card-header">
        <div class="card-title">
          Pedidos Online
        </div>
        <span v-if="pendentes.length" class="badge badge-pending">{{ pendentes.length }} aguardando</span>
      </div>
      <div class="card-body">
        <div v-if="linkVitrine" class="vitrine-link">
          <span class="vitrine-link-rotulo">Sua vitrine pública</span>
          <input :value="linkVitrine" class="ui-input mono" readonly aria-label="Link da vitrine pública" @focus="$event.target.select()">
          <button type="button" class="btn btn-ghost btn-sm" @click="copiarLink">Copiar link</button>
          <a :href="linkVitrine" target="_blank" rel="noopener" class="btn btn-ghost btn-sm">Abrir vitrine</a>
        </div>
        <p class="vitrine-ajuda">
          Compradores reservam lotes pela vitrine. A quantidade fica reservada até você aprovar (debita o estoque)
          ou recusar (libera o lote).
        </p>
      </div>
      <div v-if="!carregando && pendentes.length === 0" class="vazio">Nenhum pedido aguardando aprovação.</div>
      <div v-else-if="pendentes.length" class="table-wrap">
        <table>
          <thead>
            <tr><th>Pedido</th><th>Produto</th><th>Comprador</th><th>Qtd</th><th>Valor estimado</th><th></th></tr>
          </thead>
          <tbody>
            <tr v-for="v in pendentes" :key="v.id">
              <td class="mono">{{ v.pedido }}<div class="sub">{{ dataHora(v.dataVenda) }}</div></td>
              <td>{{ nomeProduto(v.estoque.especie) }}<div class="sub">{{ v.estoque.familiaProdutora.nome }}</div></td>
              <td>{{ v.comprador }}<div class="sub">{{ v.contato }}</div></td>
              <td class="mono">{{ numero(v.quantidade) }} {{ v.estoque.unidade }}</td>
              <td class="mono">{{ Number(v.valorTotal) > 0 ? moeda(v.valorTotal) : 'A combinar' }}</td>
              <td>
                <div class="acoes">
                  <button class="btn btn-accent btn-sm" @click="abrirAprovacao(v)">Aprovar</button>
                  <button class="btn btn-danger-ghost btn-sm" @click="paraRecusar = v">Recusar</button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div class="two-col">
      <div class="card">
        <div class="card-header">
          <div class="card-title">
            Formalização de Saída Comercial
          </div>
        </div>
        <div class="card-body">
          <div v-if="!carregando && lotesComSaldo.length === 0" class="aviso-inline" style="margin:0 0 12px">
            Não há produtos com saldo disponível. Lance entradas na aba Estoque de Recursos.
          </div>
          <form @submit.prevent="concluir">
            <div class="form-grid" style="grid-template-columns:1fr;">
              <div class="form-group">
                <label for="ven-produto">Produto Selecionado</label>
                <select id="ven-produto" v-model="venda.estoqueId" class="ui-select" required>
                  <option value="" disabled>Selecione…</option>
                  <option v-for="l in lotesComSaldo" :key="l.id" :value="l.id">{{ rotuloLote(l) }}</option>
                </select>
              </div>
              <div class="form-grid" style="grid-template-columns:1fr 1fr;">
                <div class="form-group">
                  <label for="ven-qtd">Quantidade{{ loteSelecionado ? ` (${loteSelecionado.unidade})` : '' }}</label>
                  <input id="ven-qtd" v-model.number="venda.quantidade" type="number" min="0" step="any" class="ui-input"
                         :class="{ invalido: saldoInsuficiente }" placeholder="Ex: 10" required>
                </div>
                <div class="form-group">
                  <label for="ven-valor">Valor Total (R$)</label>
                  <input id="ven-valor" v-model.number="venda.valorTotal" type="number" min="0" step="0.01" class="ui-input"
                         :placeholder="valorSugerido != null ? `Sugestão: ${valorSugerido}` : 'Ex: 2500'" required>
                </div>
              </div>
              <div class="form-group">
                <label for="ven-comprador">Comprador / Empresa Parceira</label>
                <input id="ven-comprador" v-model="venda.comprador" type="text" class="ui-input" placeholder="Ex: Cooperativa de Cosméticos" required>
              </div>
            </div>
            <div v-if="saldoInsuficiente" class="aviso-inline">
              Saldo indisponível para esta operação (disponível: {{ numero(disponivel(loteSelecionado)) }} {{ loteSelecionado.unidade }})
            </div>
            <div class="form-footer">
              <button type="submit" class="btn btn-accent btn-full" :disabled="salvando || saldoInsuficiente">Concluir Transação</button>
            </div>
          </form>
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <div class="card-title">
            Histórico de Transações
          </div>
        </div>
        <div v-if="carregando" class="carregando">Carregando…</div>
        <div v-else-if="historico.length === 0" class="vazio">Nenhuma venda registrada ainda.</div>
        <div v-else class="table-wrap">
          <table>
            <thead>
              <tr><th>Produto</th><th>Comprador</th><th>Qtd</th><th>Faturamento</th><th>Status</th><th></th></tr>
            </thead>
            <tbody>
              <tr v-for="v in historico" :key="v.id">
                <td>
                  {{ nomeProduto(v.estoque.especie) }}
                  <div class="sub">{{ data(v.dataVenda) }}{{ v.origem === 'ONLINE' ? ` · pedido ${v.pedido}` : '' }}</div>
                </td>
                <td>{{ v.comprador }}</td>
                <td class="mono">{{ numero(v.quantidade) }} {{ v.estoque.unidade }}</td>
                <td class="mono"><strong>{{ moeda(v.valorTotal) }}</strong></td>
                <td>
                  <span class="badge" :class="CLASSE_STATUS[v.status] || 'badge-muted'">{{ v.status }}</span>
                </td>
                <td>
                  <div v-if="v.status === 'Concluído'" class="acoes">
                    <button class="btn btn-ghost btn-sm" @click="recibo = v">Recibo</button>
                    <button class="btn btn-danger-ghost btn-sm" @click="paraCancelar = v">Cancelar</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <div v-if="paraAprovar" class="modal-fundo" @click.self="paraAprovar = null" @keydown.esc="paraAprovar = null">
      <form class="modal" role="dialog" aria-modal="true" @submit.prevent="confirmarAprovacao">
        <h3>Aprovar pedido {{ paraAprovar.pedido }}?</h3>
        <p>
          {{ numero(paraAprovar.quantidade) }} {{ paraAprovar.estoque.unidade }} de {{ paraAprovar.estoque.especie.nomePopular }}
          para {{ paraAprovar.comprador }} ({{ paraAprovar.contato }}). A quantidade sai do estoque e o valor entra no faturamento.
        </p>
        <div class="form-group" style="margin-top:14px">
          <label for="apr-valor">Valor final combinado (R$)</label>
          <input id="apr-valor" v-model.number="valorAprovado" type="number" min="0" step="0.01" class="ui-input" required>
        </div>
        <div class="form-footer">
          <button type="button" class="btn btn-ghost" @click="paraAprovar = null">Voltar</button>
          <button type="submit" class="btn btn-accent" :disabled="aprovando">Aprovar e gerar recibo</button>
        </div>
      </form>
    </div>

    <ModalConfirmacao
      v-if="paraRecusar"
      :titulo="`Recusar o pedido ${paraRecusar.pedido}?`"
      :mensagem="`${numero(paraRecusar.quantidade)} ${paraRecusar.estoque.unidade} de ${paraRecusar.estoque.especie.nomePopular} voltam a ficar disponíveis na vitrine. Avise ${paraRecusar.comprador} pelo contato ${paraRecusar.contato}.`"
      texto-confirmar="Recusar pedido"
      @confirmar="confirmarRecusa"
      @cancelar="paraRecusar = null"
    />

    <ModalConfirmacao
      v-if="paraCancelar"
      titulo="Cancelar esta venda?"
      :mensagem="`${numero(paraCancelar.quantidade)} ${paraCancelar.estoque.unidade} de ${paraCancelar.estoque.especie.nomePopular} voltarão ao estoque e o valor sai do faturamento.`"
      texto-confirmar="Cancelar venda"
      @confirmar="confirmarCancelamento"
      @cancelar="paraCancelar = null"
    />

    <ReciboVenda v-if="recibo" :venda="recibo" @fechar="recibo = null" />
  </div>
</template>
