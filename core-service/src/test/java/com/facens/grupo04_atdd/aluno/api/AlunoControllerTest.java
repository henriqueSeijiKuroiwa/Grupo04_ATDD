package com.facens.grupo04_atdd.aluno.api;

import com.facens.grupo04_atdd.aluno.application.AlunoService;
import com.facens.grupo04_atdd.aluno.domain.Aluno;
import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.gamificacao.domain.Badge;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AlunoController.class)
class AlunoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AlunoService alunoService;

    private static Aluno aluno(long id, String nome) {
        Aluno aluno = new Aluno(nome);
        aluno.setId(id);
        aluno.setPlano("BASICO");
        aluno.setCreditosCursos(3);
        return aluno;
    }

    @Test
    void deveListarColaboradores() throws Exception {
        when(alunoService.listar()).thenReturn(List.of(aluno(1, "Ana"), aluno(2, "Bia")));

        mvc.perform(get("/api/alunos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].nome").value("Bia"));
    }

    @Test
    void deveConsultarPerfilComBadges() throws Exception {
        Aluno aluno = aluno(2, "Maria");
        aluno.adicionarBadge(new Badge("Primeiro Passo", "*", "d"));
        when(alunoService.buscar(2L)).thenReturn(aluno);

        mvc.perform(get("/api/alunos/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.plano").value("BASICO"))
                .andExpect(jsonPath("$.creditosCursos").value(3))
                .andExpect(jsonPath("$.badges[0]").value("Primeiro Passo"));
    }

    @Test
    void deveResponder404ComMensagemQuandoColaboradorNaoExiste() throws Exception {
        when(alunoService.buscar(99L)).thenThrow(new RecursoNaoEncontradoException("Aluno não encontrado"));

        mvc.perform(get("/api/alunos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Aluno não encontrado"));
    }

    @Test
    void deveCadastrarColaborador() throws Exception {
        when(alunoService.cadastrar("Luiz")).thenReturn(aluno(4, "Luiz"));

        mvc.perform(post("/api/alunos").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Luiz\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.nome").value("Luiz"));
    }

    @Test
    void deveResponder400QuandoNomeEmBranco() throws Exception {
        mvc.perform(post("/api/alunos").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("nome: O nome é obrigatório"));

        verifyNoInteractions(alunoService);
    }

    @Test
    void deveAssinarPlano() throws Exception {
        when(alunoService.assinarPlano(1L, "BASICO")).thenReturn(aluno(1, "João"));

        mvc.perform(put("/api/alunos/1/assinatura").param("novoPlano", "BASICO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plano").value("BASICO"));
    }

    @Test
    void deveResponder400ParaPlanoInvalido() throws Exception {
        when(alunoService.assinarPlano(1L, "OURO")).thenThrow(new IllegalArgumentException("Plano inválido: OURO"));

        mvc.perform(put("/api/alunos/1/assinatura").param("novoPlano", "OURO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Plano inválido: OURO"));
    }

    @Test
    void deveResponder422QuandoMoedasInsuficientes() throws Exception {
        when(alunoService.trocarMoedasPorCurso(1L))
                .thenThrow(new IllegalStateException("Moedas insuficientes para trocar por um novo curso."));

        mvc.perform(post("/api/alunos/1/troca-moedas"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.mensagem").value("Moedas insuficientes para trocar por um novo curso."));
    }

    @Test
    void deveTrocarMoedasPorCredito() throws Exception {
        when(alunoService.trocarMoedasPorCurso(3L)).thenReturn(aluno(3, "Henrique"));

        mvc.perform(post("/api/alunos/3/troca-moedas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3));
    }
}
