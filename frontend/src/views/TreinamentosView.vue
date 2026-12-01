<template>
  <div class="pagina">
    <header>
      <h2>Treinamento do modelo de competência</h2>
      <p>
        O pedido é gravado pelo core e enviado ao RabbitMQ; o ml-worker treina em segundo plano.
        Você pode sair da tela: o andamento fica salvo e esta lista atualiza sozinha a cada 5 s.
      </p>
    </header>

    <section class="cartao">
      <label>
        Amostras sintéticas
        <input v-model.number="amostras" type="number" min="500" max="20000" step="500" />
      </label>
      <button :disabled="enviando" @click="solicitar">
        {{ enviando ? 'Enviando...' : 'Solicitar novo treinamento' }}
      </button>
      <p v-if="aviso" class="aviso">{{ aviso }}</p>
      <p v-if="erro" class="erro">{{ erro }}</p>
    </section>

    <section class="cartao">
      <div class="titulo-lista">
        <h3>Solicitações recentes</h3>
        <small>Atualizado {{ atualizadoEm }}</small>
      </div>
      <p v-if="!treinamentos.length" class="vazio">Nenhuma solicitação ainda.</p>
      <table v-else>
        <thead>
          <tr>
            <th>Pedido</th>
            <th>Status</th>
            <th>Fila</th>
            <th>Modelo</th>
            <th>Acurácia</th>
            <th>Solicitado em</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="t in treinamentos" :key="t.id">
            <td class="id" :title="t.id">{{ t.id.slice(0, 8) }}</td>
            <td>
              <span :class="['status', t.status.toLowerCase()]">{{ ROTULOS[t.status] }}</span>
              <div v-if="t.mensagem" class="mensagem">{{ t.mensagem }}</div>
            </td>
            <td>{{ t.publicada ? 'na fila ✓' : 'aguardando broker' }}</td>
            <td>{{ t.versaoModelo ? `v${t.versaoModelo}` : '—' }}</td>
            <td>{{ t.acuracia != null ? `${(t.acuracia * 100).toFixed(1)}%` : '—' }}</td>
            <td>{{ new Date(t.criadoEm).toLocaleTimeString('pt-BR') }}</td>
          </tr>
        </tbody>
      </table>
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { api, alunoLogadoId } from '../services/api'

const ROTULOS = {
  PENDENTE: 'Pendente',
  EM_ANDAMENTO: 'Em andamento',
  CONCLUIDO: 'Concluído',
  FALHOU: 'Falhou'
}

const amostras = ref(3000)
const treinamentos = ref([])
const enviando = ref(false)
const aviso = ref('')
const erro = ref('')
const atualizadoEm = ref('—')
let temporizador = null

const carregar = async () => {
  try {
    treinamentos.value = await api('/api/treinamentos')
    atualizadoEm.value = new Date().toLocaleTimeString('pt-BR')
    erro.value = ''
  } catch (e) {
    erro.value = `Não foi possível atualizar: ${e.message}`
  }
}

// RF05: POST responde 202 na hora, mesmo com o ML parado (RNF02)
const solicitar = async () => {
  enviando.value = true
  aviso.value = ''
  erro.value = ''
  try {
    const criado = await api('/api/treinamentos', {
      method: 'POST',
      body: { solicitanteId: alunoLogadoId(), amostras: amostras.value }
    })
    aviso.value = criado.publicada
      ? `Pedido ${criado.id.slice(0, 8)} aceito e enviado à fila.`
      : `Pedido ${criado.id.slice(0, 8)} aceito e salvo; será enviado assim que o RabbitMQ voltar.`
    await carregar()
  } catch (e) {
    erro.value = e.message
  } finally {
    enviando.value = false
  }
}

onMounted(() => {
  carregar()
  temporizador = setInterval(carregar, 5000) // polling a cada 5 s
})
onUnmounted(() => clearInterval(temporizador))
</script>

<style scoped>
.pagina { max-width: 900px; margin: 2rem auto; padding: 0 1rem; font-family: sans-serif; }
.cartao {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  padding: 1.5rem;
  margin-top: 1.5rem;
}
label { display: inline-flex; flex-direction: column; gap: 0.4rem; margin-right: 1rem; font-weight: 500; }
input { padding: 0.6rem; border: 1px solid #ccc; border-radius: 4px; width: 160px; }
button {
  background: #00695c;
  color: #fff;
  border: none;
  border-radius: 4px;
  padding: 0.8rem 1.4rem;
  font-weight: bold;
  cursor: pointer;
  vertical-align: bottom;
}
button:disabled { opacity: 0.6; }
.aviso { margin-top: 1rem; color: #2e7d32; }
.erro { margin-top: 1rem; color: #c62828; }
.titulo-lista { display: flex; justify-content: space-between; align-items: baseline; }
.titulo-lista small { color: #888; }
.vazio { color: #777; }
table { width: 100%; border-collapse: collapse; }
th, td { text-align: left; padding: 0.6rem; border-bottom: 1px solid #eee; }
.id { font-family: monospace; }
.status { padding: 0.2rem 0.6rem; border-radius: 12px; font-size: 0.85rem; font-weight: 600; }
.status.pendente { background: #eceff1; color: #455a64; }
.status.em_andamento { background: #fff3e0; color: #e65100; }
.status.concluido { background: #e8f5e9; color: #2e7d32; }
.status.falhou { background: #ffebee; color: #c62828; }
.mensagem { font-size: 0.8rem; color: #c62828; margin-top: 0.3rem; }
</style>
