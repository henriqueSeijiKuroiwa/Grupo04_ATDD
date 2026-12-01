package com.facens.grupo04_atdd.aluno.application;

import com.facens.grupo04_atdd.aluno.domain.Aluno;
import com.facens.grupo04_atdd.aluno.internal.persistence.AlunoRepository;
import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Casos de uso do colaborador (Aluno): RF01 cadastro/consulta, assinatura e troca de moedas. */
@Service
public class AlunoService {

    static final Set<String> PLANOS_VALIDOS = Set.of("NENHUM", "BASICO", "PREMIUM");
    static final int CREDITOS_INICIAIS_BASICO = 3;

    private final AlunoRepository alunoRepository;

    // Custo configurável para a troca
    private static final int CUSTO_CURSO_EM_MOEDAS = 1;

    public AlunoService(AlunoRepository alunoRepository) {
        this.alunoRepository = alunoRepository;
    }

    @Transactional(readOnly = true)
    public List<Aluno> listar() {
        return alunoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Aluno buscar(Long alunoId) {
        return alunoRepository.findById(alunoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aluno não encontrado"));
    }

    @Transactional(readOnly = true)
    public boolean existe(Long alunoId) {
        return alunoId != null && alunoRepository.existsById(alunoId);
    }

    /** RF01: cadastra um colaborador no plano básico, com os créditos iniciais. */
    @Transactional
    public Aluno cadastrar(String nome) {
        Aluno aluno = new Aluno(nome.trim());
        aluno.setPlano("BASICO");
        aluno.setCreditosCursos(CREDITOS_INICIAIS_BASICO);
        return alunoRepository.save(aluno);
    }

    @Transactional
    public Aluno assinarPlano(Long alunoId, String novoPlano) {
        String plano = novoPlano == null ? "" : novoPlano.trim().toUpperCase(Locale.ROOT);
        if (!PLANOS_VALIDOS.contains(plano)) {
            throw new IllegalArgumentException("Plano inválido: " + novoPlano + ". Use NENHUM, BASICO ou PREMIUM.");
        }

        Aluno aluno = buscar(alunoId);
        aluno.setPlano(plano);

        // Regra de negócio: se assinou o básico pela primeira vez, ganha os créditos iniciais
        if ("BASICO".equals(plano) && aluno.getCreditosCursos() == 0) {
            aluno.setCreditosCursos(CREDITOS_INICIAIS_BASICO);
        }
        return alunoRepository.save(aluno);
    }

    @Transactional
    public Aluno trocarMoedasPorCurso(Long alunoId) {
        Aluno aluno = buscar(alunoId);

        if (aluno.getMoedas() < CUSTO_CURSO_EM_MOEDAS) {
            throw new IllegalStateException("Moedas insuficientes para trocar por um novo curso.");
        }

        // Subtrai as moedas e adiciona o crédito para se matricular em um novo curso
        aluno.setMoedas(aluno.getMoedas() - CUSTO_CURSO_EM_MOEDAS);
        aluno.adicionarCreditosCursos(1);

        return alunoRepository.save(aluno);
    }
}
