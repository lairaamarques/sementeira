import { reactive, computed } from 'vue'

const CHAVE = 'sementeira.sessao'

function carregar() {
  try {
    const salva = JSON.parse(sessionStorage.getItem(CHAVE))
    if (salva?.token && new Date(salva.expiraEm) > new Date()) return salva
  } catch {
    return null
  }
  return null
}

export const sessao = reactive({ dados: carregar(), aviso: '' })

export const autenticado = computed(() => !!sessao.dados)

export function token() {
  return sessao.dados?.token ?? null
}

export function iniciarSessao(dados) {
  sessao.dados = dados
  sessao.aviso = ''
  try {
    sessionStorage.setItem(CHAVE, JSON.stringify(dados))
  } catch {
  }
}

export function atualizarUsuario(usuario) {
  if (sessao.dados) iniciarSessao({ ...sessao.dados, usuario })
}

export function encerrarSessao(aviso = '') {
  sessao.dados = null
  sessao.aviso = aviso
  try {
    sessionStorage.removeItem(CHAVE)
  } catch {
  }
}
