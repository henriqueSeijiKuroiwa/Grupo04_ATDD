<template>
  <div class="pagina">
    <header>
      <h2>Avaliação de competência</h2>
      <p>
        Informe sua experiência e dedicação. O modelo de ML (ml-service) combina esses dados
        com seus cursos concluídos e notas na plataforma para estimar seu nível.
      </p>
    </header>

    <section class="cartao">
      <div class="campos">
        <label>
          Anos de experiência na área
          <input v-model.number="anosExperiencia" type="number" min="0" max="60" step="0.5" />
        </label>
        <label>
          Horas de estudo por semana
          <input v-model.number="horasEstudoSemana" type="number" min="0" max="100" step="1" />
        </label>
      </div>
      <button class="btn-classificar" :disabled="classificando" @click="classificarNivel">
        {{ classificando ? 'Classificando...' : 'Classificar meu nível' }}
      </button>
      <p v-if="erro" :class="['aviso', { indisponivel: indisponivel }]">{{ erro }}</p>
    </section>

    <section v-if="resultado" class="cartao resultado">
      <h3>Seu nível: <span :class="['nivel', resultado.nivel]">{{ rotulo(resultado.nivel) }}</span></h3>
      <p class="confianca">Confiança do modelo: <strong>{{ (resultado.probabilidade * 100).toFixed(0) }}%</strong></p>
      <table>
        <tbody>
          <tr><th>Cursos concluídos (plataforma)</th><td>{{ resultado.cursosConcluidos }}</td></tr>
          <tr><th>Média das notas (plataforma)</th><td>{{ resultado.mediaNotas.toFixed(2) }}</td></tr>
          <tr><th>Anos de experiência (autoavaliação)</th><td>{{ resultado.anosExperiencia }}</td></tr>
          <tr><th>Horas de estudo/semana (autoavaliação)</th><td>{{ resultado.horasEstudoSemana }}</td></tr>
          <tr><th>Versão do modelo</th><td>v{{ resultado.versaoModelo }}</td></tr>
          <tr><th>Classificado em</th><td>{{ new Date(resultado.classificadoEm).toLocaleString('pt-BR') }}</td></tr>
        </tbody>
      </table>
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { api, alunoLogadoId } from '../services/api'

const anosExperiencia = ref(2)
const horasEstudoSemana = ref(5)
const resultado = ref(null)
const classificando = ref(false)
const erro = ref('')
const indisponivel = ref(false)

const ROTULOS = { iniciante: 'Iniciante', intermediario: 'Intermediário', avancado: 'Avançado' }
const rotulo = (nivel) => ROTULOS[nivel] || nivel

// Última classificação salva: aparece mesmo com o ML fora do ar
const carregarUltima = async () => {
  try {
    resultado.value = await api(`/api/alunos/${alunoLogadoId()}/classificacao`)
    anosExperiencia.value = resultado.value.anosExperiencia
    horasEstudoSemana.value = resultado.value.horasEstudoSemana
  } catch (e) {
    if (e.status !== 404) erro.value = e.message
  }
}

// RF02: REST síncrono (core → ml-service, timeout de 2 s)
const classificarNivel = async () => {
  classificando.value = true
  erro.value = ''
  indisponivel.value = false
  try {
    resultado.value = await api(`/api/alunos/${alunoLogadoId()}/classificacao`, {
      method: 'POST',
      body: { anosExperiencia: anosExperiencia.value, horasEstudoSemana: horasEstudoSemana.value }
    })
  } catch (e) {
    indisponivel.value = e.status === 503
    erro.value = e.message
  } finally {
    classificando.value = false
  }
}

onMounted(carregarUltima)
</script>

<style scoped>
.pagina { max-width: 760px; margin: 2rem auto; padding: 0 1rem; font-family: sans-serif; }
.cartao {
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  padding: 1.5rem;
  margin-top: 1.5rem;
}
.campos { display: flex; gap: 1.5rem; flex-wrap: wrap; margin-bottom: 1rem; }
.campos label { display: flex; flex-direction: column; gap: 0.4rem; font-weight: 500; flex: 1; min-width: 220px; }
.campos input { padding: 0.6rem; border: 1px solid #ccc; border-radius: 4px; }
.btn-classificar {
  background: #6a1b9a;
  color: #fff;
  border: none;
  border-radius: 4px;
  padding: 0.8rem 1.6rem;
  font-weight: bold;
  cursor: pointer;
}
.btn-classificar:disabled { opacity: 0.6; cursor: wait; }
.aviso { margin-top: 1rem; padding: 0.8rem; border-radius: 4px; background: #ffebee; color: #c62828; }
.aviso.indisponivel { background: #fff8e1; color: #8d6e00; }
.nivel { padding: 0.2rem 0.7rem; border-radius: 12px; }
.nivel.iniciante { background: #e3f2fd; color: #1565c0; }
.nivel.intermediario { background: #fff3e0; color: #e65100; }
.nivel.avancado { background: #e8f5e9; color: #2e7d32; }
.confianca { color: #555; }
table { width: 100%; border-collapse: collapse; margin-top: 1rem; }
th, td { text-align: left; padding: 0.5rem; border-bottom: 1px solid #eee; }
th { font-weight: 500; color: #555; width: 60%; }
</style>
