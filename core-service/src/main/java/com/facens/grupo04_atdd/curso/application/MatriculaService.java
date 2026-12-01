package com.facens.grupo04_atdd.curso.application;

import com.facens.grupo04_atdd.aluno.domain.Aluno;
import com.facens.grupo04_atdd.aluno.internal.persistence.AlunoRepository;
import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.curso.domain.Curso;
import com.facens.grupo04_atdd.curso.domain.Matricula;
import com.facens.grupo04_atdd.curso.internal.persistence.CursoRepository;
import com.facens.grupo04_atdd.curso.internal.persistence.MatriculaRepository;
import com.facens.grupo04_atdd.gamificacao.api.CursoConcluidoEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MatriculaService {

    /** Regra da AC1 (BDD): média MAIOR OU IGUAL a 7,0 dá direito a +3 cursos. */
    static final double MEDIA_PARA_BONUS = 7.0;
    static final int CREDITOS_DE_BONUS = 3;

    private final CursoRepository cursoRepository;
    private final MatriculaRepository matriculaRepository;
    private final AlunoRepository alunoRepository;
    private final ApplicationEventPublisher eventPublisher;

    public MatriculaService(CursoRepository cursoRepository, MatriculaRepository matriculaRepository, AlunoRepository alunoRepository, ApplicationEventPublisher eventPublisher) {
        this.cursoRepository = cursoRepository;
        this.matriculaRepository = matriculaRepository;
        this.alunoRepository = alunoRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Matricula finalizarCurso(Long matriculaId, Double notaFinal) {
        Matricula matricula = matriculaRepository.findById(matriculaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Matrícula não encontrada"));

        if ("CONCLUIDO".equals(matricula.getStatus())) {
            throw new IllegalStateException("Curso já foi finalizado.");
        }

        matricula.setNotaFinal(notaFinal);
        matricula.setStatus("CONCLUIDO");

        Aluno aluno = matricula.getAluno();
        aluno.incrementarCursosConcluidos();

        // Regra 2 (BDD da AC1): média maior ou igual a 7,0 dá direito a 3 novos cursos
        if (notaFinal >= MEDIA_PARA_BONUS) {
            aluno.adicionarCreditosCursos(CREDITOS_DE_BONUS);
        }

        // Regra 5: 12 cursos concluidos = Plano Premium + Voucher + 3 moedas
        if (aluno.getCursosConcluidos() >= 12 && !"PREMIUM".equals(aluno.getPlano())) {
            aluno.setPlano("PREMIUM");
            aluno.adicionarMoedas(3);
            aluno.setVoucherAtivo(true);
        }

        // Salva ANTES de publicar: o listener da gamificação lê o estado já persistido
        // (mesma ordem exigida no RF05, em que o evento vai para o RabbitMQ).
        alunoRepository.save(aluno);
        Matricula salva = matriculaRepository.save(matricula);
        eventPublisher.publishEvent(new CursoConcluidoEvent(aluno.getId(), notaFinal, aluno.getCursosConcluidos()));
        return salva;
    }

    @Transactional
    public Matricula matricular(Long alunoId, Long cursoId) {
        Aluno aluno = alunoRepository.findById(alunoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aluno não encontrado"));

        // Bloqueia quem não assinou nada
        if ("NENHUM".equals(aluno.getPlano())) {
            throw new IllegalStateException("Você precisa de uma assinatura para se matricular.");
        }

        Curso curso = cursoRepository.findById(cursoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Curso não encontrado"));

        // Regra: Apenas cursos PREMIUM consomem créditos
        if ("PREMIUM".equals(curso.getPlanoRequerido())) {
            if (aluno.getCreditosCursos() <= 0) {
                throw new IllegalStateException("Você não possui créditos suficientes para este curso Premium.");
            }
            aluno.setCreditosCursos(aluno.getCreditosCursos() - 1);
        }

        // Se for "BASICO", passa direto e não debita nada do saldo

        alunoRepository.save(aluno);

        Matricula matricula = new Matricula();
        matricula.setAluno(aluno);
        matricula.setCurso(curso);
        matricula.setStatus("EM_ANDAMENTO");

        return matriculaRepository.save(matricula);
    }

    @Transactional(readOnly = true)
    public List<Matricula> listarPorAluno(Long alunoId) {
        return matriculaRepository.findByAlunoIdOrderByIdAsc(alunoId);
    }
}
