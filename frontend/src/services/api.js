// Cliente HTTP único do front.
// O front fala SOMENTE com o gateway, por caminho relativo (/api/...):
//  - no Docker, o Nginx do container `frontend` repassa /api/ para o gateway;
//  - no `npm run dev`, o proxy do Vite (vite.config.js) faz o mesmo.
// VITE_API_URL permite apontar para outro gateway, se necessário.
const API_BASE = import.meta.env.VITE_API_URL ?? ''

export class ApiError extends Error {
  constructor(status, mensagem, corpo) {
    super(mensagem)
    this.status = status
    this.corpo = corpo
  }
}

export async function api(caminho, { method = 'GET', body, headers = {} } = {}) {
  const resposta = await fetch(`${API_BASE}${caminho}`, {
    method,
    headers: {
      ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      // Identifica o colaborador da sessão para o ia-service (RF03/RF04)
      ...(localStorage.getItem('alunoId') ? { 'X-Colaborador-Id': localStorage.getItem('alunoId') } : {}),
      ...headers
    },
    body: body !== undefined ? JSON.stringify(body) : undefined
  })

  const texto = await resposta.text()
  let corpo = null
  try {
    corpo = texto ? JSON.parse(texto) : null
  } catch {
    corpo = texto
  }

  if (!resposta.ok) {
    const mensagem = (corpo && corpo.mensagem) || `Erro HTTP ${resposta.status}`
    throw new ApiError(resposta.status, mensagem, corpo)
  }
  return corpo
}

export function alunoLogadoId() {
  return Number(localStorage.getItem('alunoId') || 1)
}
