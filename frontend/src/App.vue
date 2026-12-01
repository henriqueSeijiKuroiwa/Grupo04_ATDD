<template>
  <nav v-if="route.name !== 'login'" class="menu">
    <strong class="marca">Educação Continuada</strong>
    <RouterLink v-for="item in menu" :key="item.to" :to="item.to">{{ item.rotulo }}</RouterLink>
    <span class="espaco"></span>
    <span class="usuario">Colaborador #{{ alunoId }}</span>
    <button class="sair" @click="sair">Trocar colaborador</button>
  </nav>
  <router-view />
</template>

<script setup>
import { computed } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { alunoLogadoId } from './services/api'

const route = useRoute()
const router = useRouter()

// Cada requisito acrescenta aqui o item da sua tela
const menu = [
  { to: '/cursos', rotulo: 'Cursos' },
  { to: '/ranking', rotulo: 'Ranking' },
  { to: '/competencia', rotulo: 'Meu nível (ML)' },
  { to: '/treinamentos', rotulo: 'Treinamentos' },
  { to: '/recomendacoes', rotulo: 'Recomendações (RAG)' },
  { to: '/assistente', rotulo: 'Assistente (agente)' }
]

// Recalcula ao trocar de rota (o login grava o id no localStorage)
const alunoId = computed(() => (route.fullPath, alunoLogadoId()))

const sair = () => {
  localStorage.removeItem('alunoId')
  router.push('/')
}
</script>

<style>
.menu {
  display: flex;
  align-items: center;
  gap: 1rem;
  padding: 0.8rem 1.2rem;
  background: #0d47a1;
  color: #fff;
  flex-wrap: wrap;
}
.menu a {
  color: #e3f2fd;
  text-decoration: none;
  padding: 0.3rem 0.6rem;
  border-radius: 4px;
}
.menu a.router-link-active {
  background: rgba(255, 255, 255, 0.2);
  color: #fff;
}
.menu .marca { font-size: 1.1rem; margin-right: 0.5rem; }
.menu .espaco { flex: 1; }
.menu .usuario { font-size: 0.9rem; opacity: 0.85; }
.menu .sair {
  background: transparent;
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.6);
  border-radius: 4px;
  padding: 0.3rem 0.7rem;
  cursor: pointer;
}
</style>
