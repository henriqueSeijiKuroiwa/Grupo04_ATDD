<template>
  <div class="painel-container">

    <div v-if="carregando" class="loading-state">
      A carregar os dados do seu perfil...
    </div>

    <!-- O v-else garante que a tela só renderiza quando a API responder -->
    <header v-else class="painel-header sua-classe-do-cartao-branco">
      <div class="perfil-info">
        <h2>Olá, {{ aluno.nome }}!</h2>
        <div class="badges-status">
          <span :class="['badge-plano', aluno.plano.toLowerCase()]">
            Plano {{ aluno.plano }}
          </span>
          <span v-if="aluno.voucherAtivo" class="badge-voucher">
            Voucher de Projeto Ativo
          </span>
        </div>
      </div>

      <!-- Banner para usuários sem plano -->
      <div v-if="aluno.plano === 'NENHUM'" class="alerta-assinatura">
        <p>Você não possui uma assinatura ativa no momento.</p>
        <button @click="assinarPlano('BASICO')" class="btn-assinar">
          Assinar Plano Básico (Grátis)
        </button>
      </div>

      <div class="recursos-info">
        <div class="recurso-card">
          <span class="recurso-label">Créditos de Cursos:</span>
          <strong class="recurso-valor">{{ aluno.creditosCursos }}</strong>
        </div>
        <div class="recurso-card">
          <span class="recurso-label">Moedas:</span>
          <strong class="recurso-valor">{{ aluno.moedas }} 🪙</strong>
          <button
              v-if="aluno.moedas >= 1"
              class="btn-trocar"
              @click="trocarMoedas">
            Trocar por Crédito
          </button>
        </div>
      </div>
    </header>

    <p v-if="mensagemErro" class="mensagem-erro">{{ mensagemErro }}</p>

    <!-- Matrículas do colaborador: levam à aula e à avaliação final -->
    <section v-if="matriculas.length" class="cursos-section">
      <h3>Minhas matrículas</h3>
      <ul class="lista-matriculas">
        <li v-for="m in matriculas" :key="m.id">
          <span>{{ tituloDoCurso(m.cursoId) }}</span>
          <span :class="['status', m.status.toLowerCase()]">
            {{ m.status === 'CONCLUIDO' ? `Concluído (nota ${m.notaFinal})` : 'Em andamento' }}
          </span>
          <button v-if="m.status !== 'CONCLUIDO'" class="btn-continuar" @click="continuar(m)">Continuar</button>
        </li>
      </ul>
    </section>

    <!-- Seção de Cursos -->
    <section class="cursos-section">
      <h3>Cursos Disponíveis</h3>

      <div class="cursos-grid">
        <div class="curso-card" v-for="curso in cursos" :key="curso.id">
          <h4>{{ curso.titulo }}</h4>
          <p>{{ curso.descricao }}</p>

          <!-- Tag visual (Azul ou Amarela) -->
          <span :class="['curso-tag', curso.planoRequerido === 'PREMIUM' ? 'tag-premium' : 'tag-basico']">
            {{ curso.planoRequerido }}
          </span>

          <!-- Botão Inteligente de Matrícula -->
          <button
              class="btn-matricular"
              @click="matricular(curso)"
              :disabled="aluno.plano === 'NENHUM' || (curso.planoRequerido === 'PREMIUM' && aluno.creditosCursos <= 0)">

            {{ curso.planoRequerido === 'BASICO' ? 'Matricular (Grátis)' : 'Matricular (Usa 1 Crédito)' }}
          </button>
        </div>
      </div>
    </section>

  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { api, alunoLogadoId } from '../services/api'

const router = useRouter()

// Estado reativo inicializado vazio
const aluno = ref({
  nome: '',
  plano: 'BASICO',
  creditosCursos: 0,
  moedas: 0,
  voucherAtivo: false
})
const cursos = ref([])
const matriculas = ref([])
const carregando = ref(true)
const mensagemErro = ref('')

const tituloDoCurso = (cursoId) => cursos.value.find((c) => c.id === cursoId)?.titulo || `Curso #${cursoId}`

// RF01: perfil, catálogo e matrículas vêm do core-service (via gateway)
const carregarDadosPerfil = async () => {
  const id = alunoLogadoId()
  try {
    const [perfil, catalogo, minhas] = await Promise.all([
      api(`/api/alunos/${id}`),
      api('/api/cursos'),
      api(`/api/matriculas?alunoId=${id}`)
    ])
    aluno.value = perfil
    cursos.value = catalogo
    matriculas.value = minhas
  } catch (erro) {
    console.error('Erro ao obter perfil:', erro)
    mensagemErro.value = 'Erro ao carregar os dados. O gateway e o core-service estão no ar?'
  } finally {
    carregando.value = false
  }
}

const assinarPlano = async (novoPlano) => {
  try {
    aluno.value = await api(`/api/alunos/${alunoLogadoId()}/assinatura?novoPlano=${novoPlano}`, { method: 'PUT' })
    alert(`Parabéns! Sua assinatura ${novoPlano} foi ativada com sucesso.`)
  } catch (erro) {
    alert(`Não foi possível processar a assinatura: ${erro.message}`)
  }
}

const trocarMoedas = async () => {
  try {
    aluno.value = await api(`/api/alunos/${alunoLogadoId()}/troca-moedas`, { method: 'POST' })
    alert('Troca realizada com sucesso! +1 crédito de curso.')
  } catch (erro) {
    alert(erro.message)
  }
}

const matricular = async (curso) => {
  try {
    const matricula = await api('/api/matriculas', {
      method: 'POST',
      body: { alunoId: alunoLogadoId(), cursoId: curso.id }
    })
    router.push({ path: `/aula/${curso.id}`, query: { matricula: matricula.id } })
  } catch (erro) {
    alert(`Matrícula não realizada: ${erro.message}`)
  }
}

const continuar = (matricula) => {
  router.push({ path: `/aula/${matricula.cursoId}`, query: { matricula: matricula.id } })
}

// Quando o ecrã for montado, dispara o pedido de dados
onMounted(() => {
  carregarDadosPerfil()
})
</script>

<style scoped>
.mensagem-erro {
  background: #ffebee;
  color: #c62828;
  padding: 0.8rem;
  border-radius: 6px;
}
.lista-matriculas {
  list-style: none;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}
.lista-matriculas li {
  display: flex;
  align-items: center;
  gap: 1rem;
  background: #fff;
  border: 1px solid #e0e0e0;
  border-radius: 6px;
  padding: 0.6rem 1rem;
}
.lista-matriculas li span:first-child { flex: 1; font-weight: 600; }
.status.concluido { color: #2e7d32; }
.status.em_andamento { color: #ef6c00; }
.btn-continuar {
  background: #1976d2;
  color: #fff;
  border: none;
  border-radius: 4px;
  padding: 0.4rem 0.9rem;
  cursor: pointer;
}

/* Adicione estas regras para garantir que o texto não desaparece com a remoção do Dark Mode */
.sua-classe-do-cartao-branco {
  background-color: #ffffff;
  color: #333333;
  display: flex;
  justify-content: space-between;
  padding: 1.5rem;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  margin-bottom: 2rem;
}

.loading-state {
  text-align: center;
  padding: 2rem;
  font-size: 1.2rem;
  color: #666;
}

.recurso-card {
  color: #333333;
  /* ... resto do seu CSS para os cartões ... */
}
/* ... resto dos seus estilos ... */

.alerta-assinatura {
  background-color: #fff3cd;
  color: #856404;
  padding: 1rem;
  border-radius: 8px;
  border: 1px solid #ffeeba;
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1.5rem;
  width: 100%;
}

.btn-assinar {
  background-color: #28a745;
  color: white;
  border: none;
  padding: 0.6rem 1.2rem;
  border-radius: 4px;
  font-weight: bold;
  cursor: pointer;
  transition: 0.2s;
}

.btn-assinar:hover {
  background-color: #218838;
}

.curso-tag {
  display: inline-block;
  padding: 0.2rem 0.5rem;
  font-size: 0.75rem;
  font-weight: bold;
  border-radius: 4px;
  margin-bottom: 0.5rem;
}
.tag-basico {
  background-color: #e3f2fd;
  color: #1976d2;
}
.tag-premium {
  background-color: #fff3cd;
  color: #856404;
}

.cursos-section {
  margin-top: 2rem;
}

.cursos-section h3 {
  margin-bottom: 1rem;
  color: #333;
}

.cursos-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 1.5rem;
}

.curso-card {
  background-color: white;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  padding: 1.5rem;
  display: flex;
  flex-direction: column;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
}

.curso-card h4 {
  color: #333;
  margin-bottom: 0.5rem;
  font-weight: bold;
}

.curso-card p {
  color: #666;
  font-size: 0.9rem;
  margin-bottom: 1rem;
  flex-grow: 1; /* Empurra o botão e a tag para o fundo */
}

.btn-matricular {
  margin-top: 0.5rem;
  padding: 0.8rem;
  border: none;
  border-radius: 4px;
  background-color: #2196f3;
  color: white;
  font-weight: bold;
  cursor: pointer;
  transition: background-color 0.2s;
}

.btn-matricular:hover:not(:disabled) {
  background-color: #1976d2;
}

.btn-matricular:disabled {
  background-color: #e0e0e0;
  color: #888;
  cursor: not-allowed;
}
</style>