import axios from 'axios'
import { token, encerrarSessao } from './sessao'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8081/api',
})

api.interceptors.request.use((config) => {
  const t = token()
  if (t) config.headers.Authorization = `Bearer ${t}`
  return config
})

api.interceptors.response.use(
  (resposta) => resposta,
  (error) => {
    const ehLogin = error.config?.url === '/auth/login'
    if (error.response?.status === 401 && !ehLogin && token()) {
      encerrarSessao('Sua sessão expirou. Entre novamente.')
    }
    return Promise.reject(error)
  },
)

export const authApi = {
  entrar: (email, senha) => api.post('/auth/login', { email, senha }).then(r => r.data),
  cadastrar: (nome, email, senha) => api.post('/auth/cadastro', { nome, email, senha }).then(r => r.data),
  eu: () => api.get('/auth/me').then(r => r.data),
  trocarSenha: (senhaAtual, novaSenha) => api.put('/auth/senha', { senhaAtual, novaSenha }),
}

export function mensagemDeErro(error) {
  if (error.response?.data?.mensagem) return error.response.data.mensagem
  if (error.request && !error.response) return 'Não foi possível falar com o servidor. O backend está rodando?'
  return 'Erro inesperado. Tente novamente.'
}

export const especiesApi = {
  listar: () => api.get('/especies').then(r => r.data),
  cadastrar: (dados) => api.post('/especies', dados).then(r => r.data),
  atualizar: (id, dados) => api.put(`/especies/${id}`, dados).then(r => r.data),
  inativar: (id) => api.patch(`/especies/${id}/inativar`),
}

export const estoqueApi = {
  listar: () => api.get('/estoque').then(r => r.data),
  lancarEntrada: (dados) => api.post('/estoque', dados).then(r => r.data),
  desfazerEntrada: (id) => api.delete(`/estoque/${id}`),
  registrarSaida: (id, dados) => api.post(`/estoque/${id}/saidas`, dados).then(r => r.data),
  listarSaidas: () => api.get('/estoque/saidas').then(r => r.data),
  desfazerSaida: (movId) => api.delete(`/estoque/saidas/${movId}`),
  listarFamilias: () => api.get('/estoque/familias').then(r => r.data),
}

export const vendasApi = {
  listar: () => api.get('/vendas').then(r => r.data),
  registrar: (dados) => api.post('/vendas', dados).then(r => r.data),
  cancelar: (id) => api.patch(`/vendas/${id}/cancelar`).then(r => r.data),
  aprovar: (id, valorTotal) => api.patch(`/vendas/${id}/aprovar`, { valorTotal }).then(r => r.data),
  recusar: (id) => api.patch(`/vendas/${id}/recusar`).then(r => r.data),
  linkVitrine: () => api.get('/vendas/vitrine').then(r => r.data),
}

const publica = axios.create({ baseURL: api.defaults.baseURL })

export const vitrineApi = {
  ver: (codigo) => publica.get(`/vitrine/${encodeURIComponent(codigo)}`).then(r => r.data),
  pedir: (codigo, pedido) => publica.post(`/vitrine/${encodeURIComponent(codigo)}/pedidos`, pedido).then(r => r.data),
}

export const matrizesApi = {
  listar: () => api.get('/semente').then(r => r.data),
}

export const syncApi = {
  status: () => api.get('/sync/status').then(r => r.data),
}

export const indicadoresApi = {
  buscar: (especieId, inicio, fim) => api.get('/indicadores', {
    params: { especieId: especieId || undefined, inicio: inicio || undefined, fim: fim || undefined },
  }).then(r => r.data),
}
