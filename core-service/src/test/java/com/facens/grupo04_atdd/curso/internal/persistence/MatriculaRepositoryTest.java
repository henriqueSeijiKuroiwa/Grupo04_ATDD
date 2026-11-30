package com.facens.grupo04_atdd.curso.internal.persistence;

import com.facens.grupo04_atdd.aluno.domain.Aluno;
import com.facens.grupo04_atdd.aluno.internal.persistence.AlunoRepository;
import com.facens.grupo04_atdd.curso.domain.Curso;
import com.facens.grupo04_atdd.curso.domain.Matricula;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class MatriculaRepositoryTest {

    @Autowired
    private MatriculaRepository matriculaRepository;

    @Autowired
    private CursoRepository cursoRepository;

    @Autowired
    private AlunoRepository alunoRepository;

    private Matricula matricular(Aluno aluno, Curso curso) {
        Matricula matricula = new Matricula();
        matricula.setAluno(aluno);
        matricula.setCurso(curso);
        return matriculaRepository.save(matricula);
    }

    @Test
    void deveListarSomenteAsMatriculasDoAlunoEmOrdemDeId() {
        Aluno maria = alunoRepository.save(new Aluno("Maria"));
        Aluno joao = alunoRepository.save(new Aluno("João"));
        Curso java = cursoRepository.save(new Curso("Java", "d", "PREMIUM"));
        Curso vue = cursoRepository.save(new Curso("Vue", "d", "BASICO"));

        Matricula primeira = matricular(maria, java);
        matricular(joao, java);
        Matricula segunda = matricular(maria, vue);

        List<Matricula> daMaria = matriculaRepository.findByAlunoIdOrderByIdAsc(maria.getId());

        assertEquals(List.of(primeira.getId(), segunda.getId()), daMaria.stream().map(Matricula::getId).toList());
        assertEquals("EM_ANDAMENTO", daMaria.get(0).getStatus());
    }

    @Test
    void deveListarCatalogoOrdenadoPorId() {
        cursoRepository.save(new Curso("B", "d", "BASICO"));
        cursoRepository.save(new Curso("A", "d", "PREMIUM"));

        List<Curso> cursos = cursoRepository.findAll(Sort.by("id"));

        assertEquals(List.of("B", "A"), cursos.stream().map(Curso::getTitulo).toList());
    }
}
