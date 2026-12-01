package com.facens.grupo04_atdd.treinamento.adapter.out.colaborador;

import com.facens.grupo04_atdd.aluno.application.AlunoService;
import com.facens.grupo04_atdd.treinamento.adapter.in.agendamento.ReenvioDePendentesAgendado;
import com.facens.grupo04_atdd.treinamento.application.port.in.ReenviarSolicitacoesPendentesUseCase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdaptersSimplesTreinamentoTest {

    @Test
    void verificadorDelegaAoModuloAluno() {
        AlunoService alunoService = mock(AlunoService.class);
        when(alunoService.existe(2L)).thenReturn(true);
        VerificadorDeColaboradorAdapter adapter = new VerificadorDeColaboradorAdapter(alunoService);

        assertTrue(adapter.existe(2L));
        assertFalse(adapter.existe(3L));
    }

    @Test
    void agendadorDisparaOReenvio() {
        ReenviarSolicitacoesPendentesUseCase useCase = mock(ReenviarSolicitacoesPendentesUseCase.class);

        new ReenvioDePendentesAgendado(useCase).executar();

        verify(useCase).reenviarNaoPublicadas();
    }
}
