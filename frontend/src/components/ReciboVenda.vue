<script setup>
import { computed } from 'vue'
import { sessao } from '@/services/sessao'
import { numero, moeda, dataHora, nomeProduto } from '@/utils/formato'

const props = defineProps({
  venda: { type: Object, required: true },
})
const emit = defineEmits(['fechar'])

const vendedor = computed(() => sessao.dados?.usuario ?? {})
const numeroRecibo = computed(() => String(props.venda.id).padStart(6, '0'))
const precoUnitario = computed(() => {
  const q = Number(props.venda.quantidade)
  return q > 0 ? Number(props.venda.valorTotal) / q : 0
})
const emitidoEm = new Date().toISOString()

function imprimir() {
  window.print()
}
</script>

<template>
  <div class="modal-fundo" @click.self="emit('fechar')" @keydown.esc="emit('fechar')">
    <div class="modal modal-recibo" role="dialog" aria-modal="true" aria-labelledby="recibo-titulo">
      <div class="recibo">
        <div class="recibo-topo">
          <div>
            <div id="recibo-titulo" class="recibo-titulo">Recibo de Venda</div>
            <div class="recibo-sub">Sementeira · Gestão da agricultura familiar</div>
          </div>
          <div class="recibo-numero mono">Nº {{ numeroRecibo }}</div>
        </div>

        <div class="recibo-partes">
          <div>
            <div class="recibo-rotulo">Vendedor</div>
            <div>{{ vendedor.nome }}</div>
            <div class="recibo-sub">{{ vendedor.email }}</div>
          </div>
          <div>
            <div class="recibo-rotulo">Comprador</div>
            <div>{{ venda.comprador }}</div>
            <div v-if="venda.contato" class="recibo-sub">{{ venda.contato }}</div>
          </div>
        </div>

        <table class="recibo-itens">
          <thead>
            <tr><th>Produto</th><th>Família produtora</th><th>Qtd</th><th>Preço un.</th><th>Total</th></tr>
          </thead>
          <tbody>
            <tr>
              <td>{{ nomeProduto(venda.estoque.especie) }}<div class="recibo-sub"><em>{{ venda.estoque.especie.nomeCientifico }}</em></div></td>
              <td>{{ venda.estoque.familiaProdutora.nome }}</td>
              <td class="mono">{{ numero(venda.quantidade) }} {{ venda.estoque.unidade }}</td>
              <td class="mono">{{ moeda(precoUnitario) }}</td>
              <td class="mono"><strong>{{ moeda(venda.valorTotal) }}</strong></td>
            </tr>
          </tbody>
        </table>

        <div class="recibo-total">
          <span>Valor total</span>
          <strong class="mono">{{ moeda(venda.valorTotal) }}</strong>
        </div>

        <div class="recibo-detalhes">
          <div><span class="recibo-rotulo">Data da venda</span> {{ dataHora(venda.dataVenda) }}</div>
          <div><span class="recibo-rotulo">Origem</span> {{ venda.origem === 'ONLINE' ? `Pedido online ${venda.pedido}` : 'Registro direto' }}</div>
          <div><span class="recibo-rotulo">Situação</span> {{ venda.status }}</div>
          <div><span class="recibo-rotulo">Emitido em</span> {{ dataHora(emitidoEm) }}</div>
        </div>

        <div class="recibo-assinaturas">
          <div>Assinatura do vendedor</div>
          <div>Assinatura do comprador</div>
        </div>
      </div>

      <div class="form-footer recibo-acoes">
        <button type="button" class="btn btn-ghost" @click="emit('fechar')">Fechar</button>
        <button type="button" class="btn btn-accent" @click="imprimir">Imprimir ou salvar PDF</button>
      </div>
    </div>
  </div>
</template>
