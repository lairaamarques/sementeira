<script setup>
import { ref, computed, nextTick } from 'vue'
import { authApi, mensagemDeErro } from '../services/api'
import { sessao, iniciarSessao } from '../services/sessao'
import logo from '../assets/logo-sementeira-320.png'

const modo = ref('entrar')
const nome = ref('')
const email = ref('')
const senha = ref('')
const confirmacao = ref('')
const erro = ref('')
const enviando = ref(false)
const campoSenha = ref(null)
const campoNome = ref(null)
const campoEmail = ref(null)

const cadastrando = computed(() => modo.value === 'cadastrar')

async function trocarModo(novo) {
  modo.value = novo
  erro.value = ''
  senha.value = ''
  confirmacao.value = ''
  await nextTick()
  ;(novo === 'cadastrar' ? campoNome : campoEmail).value?.focus()
}

function validarCadastro() {
  if (!nome.value.trim() || !email.value.trim() || !senha.value || !confirmacao.value) {
    return 'Preencha todos os campos'
  }
  if (senha.value.length < 8) return 'A senha deve ter pelo menos 8 caracteres'
  if (senha.value !== confirmacao.value) return 'A confirmação não confere com a senha'
  return ''
}

async function enviar() {
  erro.value = ''
  if (cadastrando.value) {
    erro.value = validarCadastro()
  } else if (!email.value.trim() || !senha.value) {
    erro.value = 'Informe e-mail e senha'
  }
  if (erro.value) return

  enviando.value = true
  try {
    const dados = cadastrando.value
      ? await authApi.cadastrar(nome.value.trim(), email.value.trim(), senha.value)
      : await authApi.entrar(email.value.trim(), senha.value)
    iniciarSessao(dados)
  } catch (e) {
    erro.value = !cadastrando.value && e.response?.status === 401 ? 'Credenciais inválidas' : mensagemDeErro(e)
    senha.value = ''
    confirmacao.value = ''
    await nextTick()
    campoSenha.value?.focus()
  } finally {
    enviando.value = false
  }
}
</script>

<template>
  <div class="login-tela">
    <form class="login-card" novalidate @submit.prevent="enviar">
      <div class="login-marca">
        <img :src="logo" alt="Logo da Sementeira" class="login-logo">
        <div>
          <div class="login-titulo">Sementeira</div>
          <div class="login-sub">{{ cadastrando ? 'Criar conta' : 'Painel de Inteligência de Negócios' }}</div>
        </div>
      </div>

      <p v-if="sessao.aviso && !erro && !cadastrando" class="login-aviso">{{ sessao.aviso }}</p>
      <p v-if="erro" class="login-erro" role="alert">{{ erro }}</p>

      <div v-if="cadastrando" class="form-group">
        <label for="login-nome">Nome</label>
        <input id="login-nome" ref="campoNome" v-model="nome" type="text" class="ui-input" autocomplete="name"
               maxlength="120" placeholder="Seu nome">
      </div>
      <div class="form-group">
        <label for="login-email">E-mail</label>
        <input id="login-email" ref="campoEmail" v-model="email" type="email" class="ui-input" autocomplete="username"
               placeholder="seu@email.com" autofocus :class="{ invalido: erro && !cadastrando }">
      </div>
      <div class="form-group">
        <label for="login-senha">Senha</label>
        <input id="login-senha" ref="campoSenha" v-model="senha" type="password" class="ui-input"
               :autocomplete="cadastrando ? 'new-password' : 'current-password'"
               :placeholder="cadastrando ? 'Mínimo de 8 caracteres' : '••••••••'"
               :class="{ invalido: erro && !cadastrando }">
      </div>
      <div v-if="cadastrando" class="form-group">
        <label for="login-confirmacao">Confirmar senha</label>
        <input id="login-confirmacao" v-model="confirmacao" type="password" class="ui-input"
               autocomplete="new-password">
      </div>

      <p v-if="cadastrando" class="login-nota">
        Contas criadas aqui não têm vínculo com o app EcoSemente e não mostram matrizes.
        Para ver suas matrizes, crie a conta pelo app ou entre nele uma vez com este e-mail.
      </p>

      <button type="submit" class="btn btn-primary btn-full" :disabled="enviando">
        <template v-if="cadastrando">{{ enviando ? 'Criando conta…' : 'Criar conta' }}</template>
        <template v-else>{{ enviando ? 'Entrando…' : 'Entrar' }}</template>
      </button>

      <p class="login-alternar">
        <template v-if="cadastrando">
          Já tem conta? <button type="button" class="link" @click="trocarModo('entrar')">Entrar</button>
        </template>
        <template v-else>
          Ainda não tem conta? <button type="button" class="link" @click="trocarModo('cadastrar')">Criar conta</button>
        </template>
      </p>
    </form>
  </div>
</template>

<style scoped>
.login-tela {
  height: 100vh;
  display: flex;
  padding: 16px;
  background: radial-gradient(circle at 20% 20%, var(--forest-mid), var(--forest-deepest) 70%);
  overflow-y: auto;
}
.login-card {
  margin: auto;
  width: 100%;
  max-width: 380px;
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-lg);
  padding: 32px 28px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.login-marca {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  gap: 10px;
  margin-bottom: 8px;
}
.login-logo {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  object-fit: cover;
}
.login-titulo {
  font-size: 18px;
  font-weight: 700;
  color: var(--text-1);
}
.login-sub {
  font-size: 12px;
  color: var(--text-3);
}
.login-erro,
.login-aviso {
  font-size: 13px;
  padding: 10px 12px;
  border-radius: var(--radius-sm);
}
.login-erro {
  background: #fdecea;
  color: #a12a1b;
}
.login-aviso {
  background: var(--earth-glow);
  color: var(--earth-deep);
}
.login-nota {
  font-size: 12px;
  line-height: 1.5;
  color: var(--text-3);
}
.login-alternar {
  font-size: 13px;
  color: var(--text-2);
  text-align: center;
}
.link {
  background: none;
  border: none;
  padding: 0;
  font: inherit;
  font-weight: 600;
  color: var(--forest-mid);
  cursor: pointer;
  text-decoration: underline;
}
</style>
