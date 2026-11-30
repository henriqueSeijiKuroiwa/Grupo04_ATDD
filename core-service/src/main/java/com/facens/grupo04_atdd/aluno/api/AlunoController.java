package com.facens.grupo04_atdd.aluno.api;

import com.facens.grupo04_atdd.aluno.application.AlunoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** RF01: cadastro e consulta de colaboradores (no domínio do projeto, "Aluno"). */
@RestController
@RequestMapping("/api/alunos")
public class AlunoController {

    private final AlunoService alunoService;

    public AlunoController(AlunoService alunoService) {
        this.alunoService = alunoService;
    }

    @GetMapping
    public List<AlunoResponseDTO> listar() {
        return alunoService.listar().stream().map(AlunoResponseDTO::de).toList();
    }

    @GetMapping("/{id}")
    public AlunoResponseDTO obterPerfil(@PathVariable Long id) {
        return AlunoResponseDTO.de(alunoService.buscar(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AlunoResponseDTO cadastrar(@RequestBody @Valid AlunoRequestDTO request) {
        return AlunoResponseDTO.de(alunoService.cadastrar(request.nome()));
    }

    @PutMapping("/{id}/assinatura")
    public AlunoResponseDTO assinarPlano(@PathVariable Long id, @RequestParam String novoPlano) {
        return AlunoResponseDTO.de(alunoService.assinarPlano(id, novoPlano));
    }

    @PostMapping("/{id}/troca-moedas")
    public AlunoResponseDTO trocarMoedasPorCurso(@PathVariable Long id) {
        return AlunoResponseDTO.de(alunoService.trocarMoedasPorCurso(id));
    }
}
