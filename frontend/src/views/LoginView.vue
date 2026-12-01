<template>
  <div class="login-container">
    <div class="login-card">
      <h2>Acesso à Plataforma</h2>
      <p>Escolha o colaborador para acessar cursos, ranking e IA.</p>

      <div v-if="erro" class="erro">{{ erro }}</div>

      <div class="form-group">
        <label for="colaborador">Colaborador</label>
        <select id="colaborador" v-model="alunoSelecionado" :disabled="carregando">
          <option disabled value="">{{ carregando ? 'Carregando...' : 'Selecione...' }}</option>
          <option v-for="aluno in alunos" :key="aluno.id" :value="aluno.id">
            #{{ aluno.id }} — {{ aluno.nome }} ({{ aluno.plano }})
          </option>
        </select>
      </div>

      <button @click="entrar" class="btn-login" :disabled="!alunoSelecionado">Entrar</button>

      <hr />

      <!-- RF01: cadastro de colaborador -->
      <h3>Novo colaborador</h3>
      <div class="form-group">
        <label for="nome">Nome</label>
        <input id="nome" v-model="novoNome" type="text" placeholder="Nome completo" maxlength="120" />
      </div>
      <button @click="cadastrar" class="btn-secundario" :disabled="!novoNome.trim() || salvando">
        {{ salvando ? 'Cadastrando...' : 'Cadastrar e entrar' }}
      </button>

      <p class="mock-aviso">
        *Protótipo sem autenticação: a escolha do colaborador define o usuário da sessão.
      </p>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../services/api'

const router = useRouter()
const alunos = ref([])
const alunoSelecionado = ref('')
const novoNome = ref('')
const carregando = ref(true)
const salvando = ref(false)
const erro = ref('')

const carregarAlunos = async () => {
  try {
    alunos.value = await api('/api/alunos')
  } catch (e) {
    erro.value = 'Não foi possível carregar os colaboradores. O gateway e o core-service estão no ar?'
  } finally {
    carregando.value = false
  }
}

const entrar = () => {
  localStorage.setItem('alunoId', String(alunoSelecionado.value))
  router.push('/cursos')
}

const cadastrar = async () => {
  salvando.value = true
  erro.value = ''
  try {
    const criado = await api('/api/alunos', { method: 'POST', body: { nome: novoNome.value } })
    alunoSelecionado.value = criado.id
    entrar()
  } catch (e) {
    erro.value = e.message
  } finally {
    salvando.value = false
  }
}

onMounted(carregarAlunos)
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background-color: #f4f6f9;
}
.login-card {
  background: white;
  padding: 2.5rem;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
  width: 100%;
  max-width: 420px;
}
.form-group {
  margin-bottom: 1.2rem;
  display: flex;
  flex-direction: column;
}
.form-group label {
  margin-bottom: 0.5rem;
  font-weight: 500;
}
.form-group input, .form-group select {
  padding: 0.8rem;
  border: 1px solid #ccc;
  border-radius: 4px;
}
.btn-login, .btn-secundario {
  width: 100%;
  padding: 0.9rem;
  border: none;
  border-radius: 4px;
  font-size: 1rem;
  font-weight: bold;
  cursor: pointer;
}
.btn-login { background-color: #2196f3; color: white; }
.btn-login:hover { background-color: #1976d2; }
.btn-secundario { background-color: #e3f2fd; color: #1565c0; }
button:disabled { opacity: 0.6; cursor: not-allowed; }
hr { margin: 1.5rem 0; border: none; border-top: 1px solid #eee; }
h3 { margin-bottom: 0.8rem; }
.erro {
  background: #ffebee;
  color: #c62828;
  padding: 0.7rem;
  border-radius: 4px;
  margin-bottom: 1rem;
}
.mock-aviso {
  margin-top: 1rem;
  font-size: 0.85rem;
  color: #757575;
  text-align: center;
}
</style>
