<template>
  <div class="pagina">
    <header>
      <h2>Recomendações de cursos (RAG)</h2>
      <p>
        Conte o que você quer aprender. O ia-service busca trechos nos documentos institucionais
        (trilhas e políticas de formação) e recomenda até 3 cursos do catálogo, citando a fonte.
      </p>
    </header>

    <section class="cartao">
      <textarea v-model="objetivo" rows="3" maxlength="500"
                placeholder="Ex.: quero automatizar a entrega com Docker e pipelines"></textarea>
      <button :disabled="carregando || !objetivo.trim()" @click="recomendar">
        {{ carregando ? 'Consultando documentos...' : 'Recomendar cursos' }}
      </button>
      <p v-if="erro" class="erro">{{ erro }}</p>
    </section>

    <section v-if="resultado" class="cartao">
      <div class="cabecalho">
        <h3>Para o seu nível: {{ resultado.nivel }}</h3>
        <span :class="['modo', resultado.modo === 'IA' ? 'ia' : 'sem-ia']">
          {{ resultado.modo === 'IA' ? 'RAG + IA generativa' : 'Só documentos (sem IA generativa)' }}
        </span>
      </div>
      <p v-if="resultado.aviso" class="aviso">{{ resultado.aviso }}</p>

      <p v-if="!resultado.recomendacoes.length" class="vazio">Nenhum curso do catálogo atende a esse objetivo.</p>
      <article v-for="r in resultado.recomendacoes" :key="r.cursoId" class="recomendacao">
        <h4>{{ r.titulo }} <small>#{{ r.cursoId }}</small></h4>
        <p>{{ r.justificativa }}</p>
        <p class="fonte">Fonte: {{ r.fonte }} ({{ r.documentoId }})</p>
      </article>

      <details v-if="resultado.fontesConsultadas.length">
        <summary>Trechos consultados ({{ resultado.fontesConsultadas.length }})</summary>
        <ul>
          <li v-for="f in resultado.fontesConsultadas" :key="f.id">
            <strong>{{ f.id }} — {{ f.titulo }}</strong> (relevância {{ f.score.toFixed(2) }}): {{ f.trecho }}
          </li>
        </ul>
      </details>
    </section>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { api } from '../services/api'

const objetivo = ref('')
const resultado = ref(null)
const carregando = ref(false)
const erro = ref('')

// RF03: REST síncrono front → gateway → ia-service (→ knowledge-service e core-service)
const recomendar = async () => {
  carregando.value = true
  erro.value = ''
  try {
    resultado.value = await api('/api/ia/recomendacoes', { method: 'POST', body: { objetivo: objetivo.value } })
  } catch (e) {
    erro.value = e.message
  } finally {
    carregando.value = false
  }
}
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
textarea { width: 100%; padding: 0.7rem; border: 1px solid #ccc; border-radius: 4px; font: inherit; box-sizing: border-box; }
button {
  margin-top: 0.8rem;
  background: #283593;
  color: #fff;
  border: none;
  border-radius: 4px;
  padding: 0.8rem 1.4rem;
  font-weight: bold;
  cursor: pointer;
}
button:disabled { opacity: 0.6; }
.erro { margin-top: 1rem; color: #c62828; }
.cabecalho { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.5rem; }
.modo { padding: 0.25rem 0.7rem; border-radius: 12px; font-size: 0.85rem; font-weight: 600; }
.modo.ia { background: #e8eaf6; color: #283593; }
.modo.sem-ia { background: #fff8e1; color: #8d6e00; }
.aviso { color: #8d6e00; }
.vazio { color: #777; }
.recomendacao { border-left: 4px solid #283593; padding: 0.4rem 1rem; margin: 1rem 0; background: #fafafa; }
.recomendacao h4 { margin: 0 0 0.3rem; }
.recomendacao small { color: #888; font-weight: normal; }
.fonte { font-size: 0.85rem; color: #555; }
details { margin-top: 1rem; color: #444; }
li { margin: 0.4rem 0; font-size: 0.9rem; }
</style>
