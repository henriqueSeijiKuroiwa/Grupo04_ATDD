package com.facens.grupo04_atdd.classificacao.application.service;

import com.facens.grupo04_atdd.classificacao.application.port.in.ClassificarCompetenciaUseCase;
import com.facens.grupo04_atdd.classificacao.application.port.in.ConsultarClassificacaoUseCase;
import com.facens.grupo04_atdd.classificacao.application.port.out.ClassificacaoRepository;
import com.facens.grupo04_atdd.classificacao.application.port.out.ClassificadorDeCompetencia;
import com.facens.grupo04_atdd.classificacao.application.port.out.DesempenhoDoColaborador;
import com.facens.grupo04_atdd.classificacao.domain.Classificacao;
import com.facens.grupo04_atdd.classificacao.domain.DesempenhoNaPlataforma;
import com.facens.grupo04_atdd.classificacao.domain.PerfilDeCompetencia;
import com.facens.grupo04_atdd.classificacao.domain.ResultadoDoModelo;
import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;

import java.time.Clock;

/**
 * Casos de uso do RF02. Java puro: nenhum import de Spring, HTTP ou JPA.
 * As dependências chegam pelas portas e o bean é montado em ClassificacaoConfig.
 */
public class ClassificacaoService implements ClassificarCompetenciaUseCase, ConsultarClassificacaoUseCase {

    private final DesempenhoDoColaborador desempenhoDoColaborador;
    private final ClassificadorDeCompetencia classificador;
    private final ClassificacaoRepository repositorio;
    private final Clock relogio;

    public ClassificacaoService(DesempenhoDoColaborador desempenhoDoColaborador,
                                ClassificadorDeCompetencia classificador,
                                ClassificacaoRepository repositorio,
                                Clock relogio) {
        this.desempenhoDoColaborador = desempenhoDoColaborador;
        this.classificador = classificador;
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    @Override
    public Classificacao classificar(Comando comando) {
        // 1. Dados da plataforma (lança 404 se o colaborador não existe: o ML nem é chamado)
        DesempenhoNaPlataforma desempenho = desempenhoDoColaborador.desempenho(comando.alunoId());

        // 2. Perfil validado no domínio antes de sair do processo
        PerfilDeCompetencia perfil = new PerfilDeCompetencia(
                comando.anosExperiencia(),
                comando.horasEstudoSemana(),
                desempenho.cursosConcluidos(),
                desempenho.mediaNotas());

        // 3. Chamada síncrona ao modelo (o adapter aplica o timeout do RNF01)
        ResultadoDoModelo resultado = classificador.classificar(perfil);

        // 4. Só persiste o que o modelo de fato respondeu
        return repositorio.salvar(Classificacao.nova(comando.alunoId(), perfil, resultado, relogio.instant()));
    }

    @Override
    public Classificacao ultima(Long alunoId) {
        return repositorio.ultimaDoAluno(alunoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador ainda não foi classificado"));
    }
}
