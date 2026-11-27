<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { vitrineApi, mensagemDeErro } from '@/services/api'
import { numero, moeda } from '@/utils/formato'
import logo from '@/assets/logo-sementeira-320.png'

const props = defineProps({
  codigo: { type: String, required: true },
})

const vitrine = ref(null)
const erro = ref('')
const carregando = ref(true)
const enviando = ref(false)
const erroPedido = ref('')
const confirmado = ref(null)

const quantidades = reactive({})
const carrinho = ref([])
const comprador = reactive({ nome: '', contato: '' })

async function carregar() {
  carregando.value = true
  try {
    vitrine.value = await vitrineApi.ver(props.codigo)
    erro.value = ''
    carrinho.value = carrinho.value
      .map(c => ({ ...c, item: vitrine.value.itens.find(i => i.estoqueId === c.item.estoqueId) }))
      .filter(c => c.item)
  } catch (e) {
    erro.value = e.response?.status === 404 ? 'Esta vitrine não existe ou foi desativada.' : mensagemDeErro(e)
  } finally {
    carregando.value = false
  }
}
onMounted(carregar)

const noCarrinho = (item) => carrinho.value.find(c => c.item.estoqueId === item.estoqueId)
const excede = (item) => Number(quantidades[item.estoqueId]) > Number(item.disponivel)

function adicionar(item) {
  const q = Number(quantidades[item.estoqueId])
  if (!(q > 0) || excede(item)) return
  const existente = noCarrinho(item)
  if (existente) existente.quantidade = q
  else carrinho.value.push({ item, quantidade: q })
  quantidades[item.estoqueId] = null
}

function remover(c) {
  carrinho.value = carrinho.value.filter(x => x !== c)
}

const subtotal = (c) => (c.item.precoUnitario != null ? Number(c.item.precoUnitario) * c.quantidade : null)
const total = computed(() => carrinho.value.reduce((s, c) => s + (subtotal(c) ?? 0), 0))
const temPrecoACombinar = computed(() => carrinho.value.some(c => c.item.precoUnitario == null))

async function reservar() {
  erroPedido.value = ''
  enviando.value = true
  try {
    confirmado.value = await vitrineApi.pedir(props.codigo, {
      nome: comprador.nome,
      contato: comprador.contato,
      itens: carrinho.value.map(c => ({ estoqueId: c.item.estoqueId, quantidade: c.quantidade })),
    })
    carrinho.value = []
  } catch (e) {
    erroPedido.value = mensagemDeErro(e)
    await carregar()
  } finally {
    enviando.value = false
  }
}

function novoPedido() {
  confirmado.value = null
  carregar()
}
</script>

<template>
  <div class="vitrine">
    <header class="vitrine-topo">
      <img :src="logo" alt="" class="vitrine-logo">
      <div>
        <div class="vitrine-marca">Sementeira</div>
        <h1 v-if="vitrine">Vitrine de {{ vitrine.vendedor }}</h1>
        <h1 v-else>Vitrine</h1>
      </div>
    </header>

    <main class="vitrine-corpo">
      <div v-if="carregando && !vitrine" class="carregando">Carregando produtos…</div>
      <div v-else-if="erro" class="card"><div class="vazio">{{ erro }}</div></div>

      <div v-else-if="confirmado" class="card vitrine-confirmacao">
        <div class="card-body">
          <h2>Pedido {{ confirmado.codigo }} enviado</h2>
          <p>
            Reservamos {{ confirmado.itens }} {{ confirmado.itens === 1 ? 'produto' : 'produtos' }} para você.
            O vendedor vai conferir o pedido e entrar em contato pelo telefone ou e-mail informado para combinar a entrega e o pagamento.
          </p>
          <p v-if="Number(confirmado.totalEstimado) > 0">Valor estimado: <strong class="mono">{{ moeda(confirmado.totalEstimado) }}</strong></p>
          <p>Guarde o código <strong class="mono">{{ confirmado.codigo }}</strong> para falar sobre este pedido.</p>
          <div class="form-footer">
            <button type="button" class="btn btn-ghost" @click="novoPedido">Fazer outro pedido</button>
          </div>
        </div>
      </div>

      <div v-else class="two-col vitrine-grade">
        <div class="card">
          <div class="card-header">
            <div class="card-title">Produtos disponíveis</div>
          </div>
          <div v-if="vitrine.itens.length === 0" class="vazio">Nenhum produto disponível no momento. Volte mais tarde.</div>
          <ul v-else class="vitrine-lista">
            <li v-for="item in vitrine.itens" :key="item.estoqueId" class="vitrine-item">
              <div class="vitrine-item-info">
                <strong>{{ item.tipoRecurso }} de {{ item.especie }}</strong>
                <div class="sub"><em>{{ item.nomeCientifico }}</em> · {{ item.familia }}</div>
                <div class="sub mono">
                  {{ numero(item.disponivel) }} {{ item.unidade.toLowerCase() }} disponíveis ·
                  {{ item.precoUnitario != null ? `${moeda(item.precoUnitario)} por ${item.unidade.toLowerCase().replace(/s$/, '')}` : 'preço a combinar' }}
                </div>
              </div>
              <form class="vitrine-item-acao" @submit.prevent="adicionar(item)">
                <label :for="`qtd-${item.estoqueId}`" class="sr-only">Quantidade de {{ item.especie }}</label>
                <input :id="`qtd-${item.estoqueId}`" v-model.number="quantidades[item.estoqueId]" type="number" min="0"
                       step="any" :max="item.disponivel" class="ui-input" :class="{ invalido: excede(item) }" placeholder="Qtd">
                <button type="submit" class="btn btn-primary btn-sm" :disabled="!(quantidades[item.estoqueId] > 0) || excede(item)">
                  {{ noCarrinho(item) ? 'Atualizar' : 'Adicionar' }}
                </button>
              </form>
            </li>
          </ul>
        </div>

        <div class="card">
          <div class="card-header">
            <div class="card-title">Seu pedido</div>
          </div>
          <div class="card-body">
            <div v-if="carrinho.length === 0" class="vazio" style="padding:12px 0">Adicione produtos da lista para montar o pedido.</div>
            <ul v-else class="vitrine-carrinho">
              <li v-for="c in carrinho" :key="c.item.estoqueId">
                <div>
                  {{ c.item.tipoRecurso }} de {{ c.item.especie }}
                  <div class="sub mono">{{ numero(c.quantidade) }} {{ c.item.unidade.toLowerCase() }} · {{ subtotal(c) != null ? moeda(subtotal(c)) : 'a combinar' }}</div>
                </div>
                <button type="button" class="btn btn-danger-ghost btn-sm" @click="remover(c)">Remover</button>
              </li>
            </ul>
            <div v-if="carrinho.length" class="vitrine-total">
              <span>Total estimado</span>
              <strong class="mono">{{ moeda(total) }}{{ temPrecoACombinar ? ' + itens a combinar' : '' }}</strong>
            </div>

            <form v-if="carrinho.length" class="form-grid" style="grid-template-columns:1fr; margin-top:16px" @submit.prevent="reservar">
              <div class="form-group">
                <label for="cmp-nome">Seu nome ou empresa</label>
                <input id="cmp-nome" v-model="comprador.nome" type="text" class="ui-input" maxlength="120" minlength="2" required autocomplete="name">
              </div>
              <div class="form-group">
                <label for="cmp-contato">Telefone ou e-mail</label>
                <input id="cmp-contato" v-model="comprador.contato" type="text" class="ui-input" maxlength="120" minlength="5" required autocomplete="tel">
              </div>
              <div v-if="erroPedido" class="aviso-inline" style="margin:0">{{ erroPedido }}</div>
              <button type="submit" class="btn btn-accent btn-full" :disabled="enviando">Reservar Lote</button>
              <p class="vitrine-ajuda" style="margin:0">
                A reserva não é um pagamento. O vendedor confirma o pedido e combina a entrega com você.
              </p>
            </form>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>
