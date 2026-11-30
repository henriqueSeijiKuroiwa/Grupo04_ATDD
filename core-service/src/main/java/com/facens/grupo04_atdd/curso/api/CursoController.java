package com.facens.grupo04_atdd.curso.api;

import com.facens.grupo04_atdd.curso.application.CursoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** RF01: cadastro e consulta de cursos. Também é a fonte do catálogo para a IA (RF03). */
@RestController
@RequestMapping("/api/cursos")
public class CursoController {

    private final CursoService cursoService;

    public CursoController(CursoService cursoService) {
        this.cursoService = cursoService;
    }

    @GetMapping
    public List<CursoResponseDTO> listar() {
        return cursoService.listar().stream().map(CursoResponseDTO::de).toList();
    }

    @GetMapping("/{id}")
    public CursoResponseDTO buscar(@PathVariable Long id) {
        return CursoResponseDTO.de(cursoService.buscar(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CursoResponseDTO cadastrar(@RequestBody @Valid CursoRequestDTO request) {
        return CursoResponseDTO.de(cursoService.cadastrar(request.titulo(), request.descricao(), request.planoRequerido()));
    }
}
