<template>
  <div class="pagina">
    <header>
      <h2>Assistente de orientação (agente de IA)</h2>
      <p>
        O agente consulta seu progresso, os documentos institucionais e o catálogo. Ele pode
        <strong>propor</strong> matrículas e lembretes, mas nada é executado sem a sua autorização.
      </p>
    </header>

    <section class="cartao chat">
      <div class="mensagens">
        <p v-if="!mensagens.length" class="vazio">Ex.: "Quero trabalhar com DevOps. Monte um plano e me matricule no curso certo."</p>
        <div v-for="(m, i) in mensagens" :key="i" :class="['mensagem', m.autor]">
          <strong>{{ m.autor === 'voce' ? 'Você' : 'Assistente' }}:</strong> {{ m.texto }}
        </div>
      </div>
      <form @submit.prevent="enviar">
        <input v-model="texto" maxlength="1000" placeholder="Escreva sua mensagem..." :disabled="enviando" />
        <button :disabled="enviando || !texto.trim()">{{ enviando ? 'Pensando...' : 'Enviar' }}</button>
      </form>
      <p v-if="erro" class="erro">{{ erro }}</p>
    </section>

    <section class="cartao">
      <h3>Ações propostas pelo agente</h3>
      <p v-if="!acoes.length" class="vazio">Nenhuma ação proposta.</p>
      <ul class="acoes">
        <li v-for="a in acoes" :key="a.id" :class="a.status.toLowerCase()">
          <div>
            <span class="tipo">{{ a.tipo === 'MATRICULAR_EM_CURSO' ? 'Matrícula' : 'Lembrete' }}</span>
            {{ a.descricao }}
            <div class="status">{{ ROTULOS[a.status] }}<span v-if="a.resultado"> — {{ a.resultado }}</span></div>
          </div>
          <div v-if="a.status === 'AGUARDANDO_AUTORIZACAO'" class="botoes">
            <button class="autorizar" :disabled="decidindo === a.id" @click="decidir(a, 'autorizar')">Autorizar</button>
            <button class="recusar" :disabled="decidindo === a.id" @click="decidir(a, 'recusar')">Recusar</button>
          </div>
        </li>
      </ul>
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { api } from '../services/api'

const ROTULOS = {
  AGUARDANDO_AUTORIZACAO: 'Aguardando sua autorização',
  EM_EXECUCAO: 'Executando...',
  EXECUTADA: 'Executada',
  RECUSADA: 'Recusada por você',
  FALHOU: 'Não foi possível executar'
}

const mensagens = ref([])
const texto = ref('')
const acoes = ref([])
const enviando = ref(false)
const decidindo = ref(null)
const erro = ref('')

const carregarAcoes = async () => {
  try {
    acoes.value = await api('/api/ia/agente/acoes')
  } catch (e) {
    erro.value = e.message
  }
}

// RF04: o agente responde e só PROPÕE ações (status AGUARDANDO_AUTORIZACAO)
const enviar = async () => {
  const mensagem = texto.value.trim()
  mensagens.value.push({ autor: 'voce', texto: mensagem })
  texto.value = ''
  enviando.value = true
  erro.value = ''
  try {
    const resposta = await api('/api/ia/agente/conversas', { method: 'POST', body: { mensagem } })
    mensagens.value.push({ autor: 'agente', texto: resposta.resposta })
    await carregarAcoes()
  } catch (e) {
    erro.value = e.message
  } finally {
    enviando.value = false
  }
}

// RNF03: só aqui, com o clique do colaborador, a ação é executada
const decidir = async (acao, decisao) => {
  decidindo.value = acao.id
  erro.value = ''
  try {
    await api(`/api/ia/agente/acoes/${acao.id}/${decisao}`, { method: 'POST' })
  } catch (e) {
    erro.value = e.message
  } finally {
    decidindo.value = null
    await carregarAcoes()
  }
}

onMounted(carregarAcoes)
</script>

<style scoped>
.pagina { max-width: 860px; margin: 2rem auto; padding: 0 1rem; font-family: sans-serif; }
.cartao {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  padding: 1.5rem;
  margin-top: 1.5rem;
}
.mensagens { max-height: 320px; overflow-y: auto; margin-bottom: 1rem; }
.mensagem { padding: 0.6rem 0.8rem; border-radius: 6px; margin: 0.4rem 0; white-space: pre-wrap; }
.mensagem.voce { background: #e3f2fd; }
.mensagem.agente { background: #f3e5f5; }
form { display: flex; gap: 0.5rem; }
input { flex: 1; padding: 0.7rem; border: 1px solid #ccc; border-radius: 4px; }
button { border: none; border-radius: 4px; padding: 0.6rem 1.1rem; font-weight: bold; cursor: pointer; background: #6a1b9a; color: #fff; }
button:disabled { opacity: 0.6; }
.erro { color: #c62828; margin-top: 0.8rem; }
.vazio { color: #777; }
.acoes { list-style: none; padding: 0; }
.acoes li {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
  border: 1px solid #e0e0e0;
  border-left-width: 5px;
  border-radius: 6px;
  padding: 0.7rem 1rem;
  margin: 0.6rem 0;
}
.acoes li.aguardando_autorizacao { border-left-color: #ef6c00; }
.acoes li.executada { border-left-color: #2e7d32; }
.acoes li.recusada { border-left-color: #9e9e9e; }
.acoes li.falhou { border-left-color: #c62828; }
.tipo { font-size: 0.75rem; background: #eee; padding: 0.15rem 0.5rem; border-radius: 10px; margin-right: 0.4rem; }
.status { font-size: 0.85rem; color: #555; margin-top: 0.3rem; }
.botoes { display: flex; gap: 0.4rem; }
.autorizar { background: #2e7d32; }
.recusar { background: #9e9e9e; }
</style>
