<!-- src/views/AvaliacaoView.vue -->
<template>
  <div class="avaliacao-container">
    <h2>Avaliação Final do Curso</h2>
    <p>Selecione a nota obtida pelo aluno neste protótipo:</p>

    <div class="form-group">
      <label for="nota">Nota Final:</label>
      <select id="nota" v-model="notaSelecionada">
        <option disabled value="">Escolha uma nota...</option>
        <option value="5.0">5.0 (Abaixo da média)</option>
        <option value="7.0">7.0 (Na média - Ganha 3 cursos)</option>
        <option value="7.5">7.5 (Acima da média - Ganha 3 cursos)</option>
        <option value="10.0">10.0 (Nota Máxima - Ganha 3 cursos)</option>
      </select>
    </div>

    <button @click="enviarAvaliacao" :disabled="!notaSelecionada">
      Finalizar Curso
    </button>

    <p v-if="mensagem" :class="['feedback', { erro: falhou }]">{{ mensagem }}</p>
    <button v-if="concluido" class="btn-voltar" @click="router.push('/cursos')">Voltar aos cursos</button>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../services/api'

const route = useRoute()
const router = useRouter()
const notaSelecionada = ref('')
const mensagem = ref('')
const falhou = ref(false)
const concluido = ref(false)

const enviarAvaliacao = async () => {
  const notaFinal = parseFloat(notaSelecionada.value)
  try {
    falhou.value = false
    await api(`/api/matriculas/${route.params.matriculaId}/finalizar`, {
      method: 'POST',
      body: { notaFinal }
    })
    concluido.value = true
    mensagem.value = `Curso finalizado com sucesso! Nota: ${notaFinal}.`
    // Regra da AC1: média MAIOR OU IGUAL a 7,0 → +3 cursos
    if (notaFinal >= 7.0) {
      mensagem.value += ' Parabéns, você ganhou 3 novos créditos de curso!'
    }
  } catch (error) {
    falhou.value = true
    mensagem.value = `Erro ao processar a avaliação: ${error.message}`
  }
}
</script>

<style scoped>
.avaliacao-container {
  max-width: 400px;
  margin: 2rem auto;
  padding: 1.5rem;
  border: 1px solid #ccc;
  border-radius: 8px;
}
.form-group {
  margin-bottom: 1rem;
}
select, button {
  width: 100%;
  padding: 0.5rem;
  margin-top: 0.5rem;
}
.feedback {
  margin-top: 1rem;
  color: green;
  font-weight: bold;
}
.feedback.erro {
  color: #c62828;
}
</style>