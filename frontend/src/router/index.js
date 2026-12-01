import { createRouter, createWebHistory } from 'vue-router'
import LoginView from '../views/LoginView.vue'
import PlanosCursosView from '../views/PlanosCursosView.vue'
import AulaView from '../views/AulaView.vue'
import AvaliacaoView from '../views/AvaliacaoView.vue'
import RankingView from '../views/RankingView.vue'
import CompetenciaView from '../views/CompetenciaView.vue'
import TreinamentosView from '../views/TreinamentosView.vue'
import RecomendacoesView from '../views/RecomendacoesView.vue'
import AssistenteView from '../views/AssistenteView.vue'

const router = createRouter({
    history: createWebHistory(import.meta.env.BASE_URL),
    routes: [
        { path: '/', name: 'login', component: LoginView },
        { path: '/cursos', name: 'cursos', component: PlanosCursosView },
        { path: '/aula/:id', name: 'aula', component: AulaView },
        { path: '/avaliacao/:matriculaId', name: 'avaliacao', component: AvaliacaoView },
        { path: '/ranking', name: 'ranking', component: RankingView },
        { path: '/competencia', name: 'competencia', component: CompetenciaView },
        { path: '/treinamentos', name: 'treinamentos', component: TreinamentosView },
        { path: '/recomendacoes', name: 'recomendacoes', component: RecomendacoesView },
        { path: '/assistente', name: 'assistente', component: AssistenteView }
    ]
})

export default router