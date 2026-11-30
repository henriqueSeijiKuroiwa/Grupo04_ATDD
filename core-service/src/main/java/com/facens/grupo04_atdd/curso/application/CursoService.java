package com.facens.grupo04_atdd.curso.application;

import com.facens.grupo04_atdd.compartilhado.api.RecursoNaoEncontradoException;
import com.facens.grupo04_atdd.curso.domain.Curso;
import com.facens.grupo04_atdd.curso.internal.persistence.CursoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/** RF01: cadastro e consulta do catálogo de cursos. */
@Service
public class CursoService {

    static final Set<String> PLANOS_DE_CURSO = Set.of("BASICO", "PREMIUM");

    private final CursoRepository cursoRepository;

    public CursoService(CursoRepository cursoRepository) {
        this.cursoRepository = cursoRepository;
    }

    @Transactional(readOnly = true)
    public List<Curso> listar() {
        return cursoRepository.findAll(Sort.by("id"));
    }

    @Transactional(readOnly = true)
    public Curso buscar(Long cursoId) {
        return cursoRepository.findById(cursoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Curso não encontrado"));
    }

    @Transactional
    public Curso cadastrar(String titulo, String descricao, String planoRequerido) {
        String plano = planoRequerido == null ? "BASICO" : planoRequerido.trim().toUpperCase(Locale.ROOT);
        if (!PLANOS_DE_CURSO.contains(plano)) {
            throw new IllegalArgumentException("Plano requerido inválido: " + planoRequerido + ". Use BASICO ou PREMIUM.");
        }
        return cursoRepository.save(new Curso(titulo.trim(), descricao, plano));
    }
}
