<script setup>
import { ref, onMounted } from 'vue'
import { authApi, mensagemDeErro } from '../services/api'
import { mostrarToast } from '../services/toast'

const emit = defineEmits(['fechar'])

const atual = ref('')
const nova = ref('')
const confirmacao = ref('')
const erro = ref('')
const salvando = ref(false)
const campoAtual = ref(null)

onMounted(() => campoAtual.value?.focus())

async function salvar() {
  erro.value = ''
  if (!atual.value || !nova.value || !confirmacao.value) {
    erro.value = 'Preencha todos os campos'
    return
  }
  if (nova.value.length < 8) {
    erro.value = 'A nova senha deve ter pelo menos 8 caracteres'
    return
  }
  if (nova.value !== confirmacao.value) {
    erro.value = 'A confirmação não confere com a nova senha'
    return
  }
  salvando.value = true
  try {
    await authApi.trocarSenha(atual.value, nova.value)
    mostrarToast('Senha alterada com sucesso')
    emit('fechar')
  } catch (e) {
    erro.value = mensagemDeErro(e)
  } finally {
    salvando.value = false
  }
}
</script>

<template>
  <div class="modal-fundo" @click.self="emit('fechar')" @keydown.esc="emit('fechar')">
    <form class="modal" role="dialog" aria-modal="true" aria-labelledby="titulo-trocar-senha"
          novalidate @submit.prevent="salvar">
      <h3 id="titulo-trocar-senha">Trocar senha</h3>

      <p v-if="erro" class="modal-erro" role="alert">{{ erro }}</p>

      <div class="form-group">
        <label for="senha-atual">Senha atual</label>
        <input id="senha-atual" ref="campoAtual" v-model="atual" type="password" class="ui-input"
               autocomplete="current-password">
      </div>
      <div class="form-group">
        <label for="senha-nova">Nova senha</label>
        <input id="senha-nova" v-model="nova" type="password" class="ui-input" autocomplete="new-password"
               placeholder="Mínimo de 8 caracteres">
      </div>
      <div class="form-group">
        <label for="senha-confirmacao">Confirmar nova senha</label>
        <input id="senha-confirmacao" v-model="confirmacao" type="password" class="ui-input"
               autocomplete="new-password">
      </div>

      <div class="form-footer">
        <button type="button" class="btn btn-ghost" @click="emit('fechar')">Cancelar</button>
        <button type="submit" class="btn btn-primary" :disabled="salvando">
          {{ salvando ? 'Salvando…' : 'Salvar nova senha' }}
        </button>
      </div>
    </form>
  </div>
</template>

<style scoped>
.modal {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.modal h3 {
  margin-bottom: 0;
}
.modal-erro {
  font-size: 13px;
  padding: 10px 12px;
  border-radius: var(--radius-sm);
  background: #fdecea;
  color: #a12a1b;
}
.modal .form-footer {
  margin-top: 6px;
}
</style>
