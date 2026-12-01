package com.facens.grupo04_atdd.gamificacao.api;

import com.facens.grupo04_atdd.aluno.domain.Aluno;
import com.facens.grupo04_atdd.gamificacao.application.GamificacaoService;
import com.facens.grupo04_atdd.gamificacao.domain.Badge;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RankingController.class)
class RankingControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GamificacaoService gamificacaoService;

    @Test
    void deveRetornarRankingComNomeEBadges() throws Exception {
        Aluno lider = new Aluno("Henrique");
        lider.setId(3L);
        lider.setPlano("PREMIUM");
        lider.setPontosRanking(130);
        lider.adicionarBadge(new Badge("Aluno Ouro", "*", "d"));
        when(gamificacaoService.obterTopRanking(10)).thenReturn(List.of(lider));

        mvc.perform(get("/api/ranking"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].alunoId").value(3))
                .andExpect(jsonPath("$[0].nome").value("Henrique"))
                .andExpect(jsonPath("$[0].pontos").value(130))
                .andExpect(jsonPath("$[0].badges[0]").value("Aluno Ouro"));
    }

    @Test
    void deveRespeitarOLimiteInformado() throws Exception {
        when(gamificacaoService.obterTopRanking(3)).thenReturn(List.of());

        mvc.perform(get("/api/ranking").param("limite", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        verify(gamificacaoService).obterTopRanking(3);
    }
}
