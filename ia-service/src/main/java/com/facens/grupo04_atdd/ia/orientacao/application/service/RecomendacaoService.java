package com.facens.grupo04_atdd.ia.orientacao.application.service;

import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.in.RecomendarCursosUseCase;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.BuscaDocumentos;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.CatalogoDeCursos;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.ColaboradorPort;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.GeradorDeRecomendacao;
import com.facens.grupo04_atdd.ia.orientacao.domain.*;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * RF03 — RAG em três passos: (1) recupera trechos dos documentos institucionais,
 * (2) o LLM sugere cursos com base SÓ nesses trechos, (3) o resultado é validado:
 * curso que não existe no catálogo ou que nenhum documento cita é descartado.
 * Sem LLM (sem OPENAI_API_KEY), o passo 2 é substituído pela própria recuperação.
 * Java puro: o bean é montado em OrientacaoConfig.
 */
public class RecomendacaoService implements RecomendarCursosUseCase {

    static final int TRECHOS_RECUPERADOS = 4;
    private static final System.Logger LOG = System.getLogger(RecomendacaoService.class.getName());

    private final ColaboradorPort colaboradores;
    private final BuscaDocumentos busca;
    private final CatalogoDeCursos catalogo;
    private final GeradorDeRecomendacao gerador;

    public RecomendacaoService(ColaboradorPort colaboradores, BuscaDocumentos busca,
                               CatalogoDeCursos catalogo, GeradorDeRecomendacao gerador) {
        this.colaboradores = colaboradores;
        this.busca = busca;
        this.catalogo = catalogo;
        this.gerador = gerador;
    }

    @Override
    public ResultadoDaRecomendacao recomendar(Long alunoId, String objetivo) {
        if (objetivo == null || objetivo.isBlank()) {
            throw new IllegalArgumentException("Descreva o objetivo de aprendizagem");
        }
        DadosDoColaborador colaborador = colaboradores.obter(alunoId);
        // (1) Recuperação pelo objetivo (o nível entra no prompt do LLM, não na busca:
        //     a palavra "nível" puxaria documentos genéricos e esconderia os do assunto)
        List<TrechoDeDocumento> trechos = busca.buscar(objetivo.trim(), TRECHOS_RECUPERADOS);
        if (trechos.isEmpty()) {
            return new ResultadoDaRecomendacao(ModoDeRecomendacao.SEM_IA, colaborador.nivelOuPadrao(), List.of(),
                    List.of(), "Nenhum documento institucional trata desse objetivo; nada a recomendar.");
        }
        Map<Long, CursoDoCatalogo> cursos = catalogo.listar().stream()
                .collect(Collectors.toMap(CursoDoCatalogo::id, Function.identity(), (a, b) -> a, LinkedHashMap::new));

        // (2) Geração (LLM) ou recuperação pura
        ModoDeRecomendacao modo = ModoDeRecomendacao.SEM_IA;
        String aviso = "IA generativa desligada (sem OPENAI_API_KEY): recomendação baseada só nos documentos.";
        List<SugestaoDoModelo> sugestoes = null;
        if (gerador.disponivel()) {
            try {
                sugestoes = gerador.gerar(colaborador, objetivo.trim(), trechos, List.copyOf(cursos.values()));
                modo = ModoDeRecomendacao.IA;
                aviso = null;
            } catch (ServicoIndisponivelException e) {
                LOG.log(System.Logger.Level.WARNING, "LLM indisponível, usando só a recuperação: {0}", e.getMessage());
                aviso = "IA generativa indisponível no momento: recomendação baseada só nos documentos.";
            }
        }
        if (sugestoes == null) {
            sugestoes = sugestoesPelaRecuperacao(trechos);
        }

        // (3) Validação: só cursos do catálogo, citados por algum documento recuperado, sem repetição
        return new ResultadoDaRecomendacao(modo, colaborador.nivelOuPadrao(),
                validar(sugestoes, trechos, cursos), trechos, aviso);
    }

    private static List<SugestaoDoModelo> sugestoesPelaRecuperacao(List<TrechoDeDocumento> trechos) {
        List<SugestaoDoModelo> sugestoes = new ArrayList<>();
        for (TrechoDeDocumento t : trechos) { // já vêm ordenados por relevância
            for (Long cursoId : t.cursos()) {
                sugestoes.add(new SugestaoDoModelo(cursoId, "Indicado em \"" + t.titulo() + "\".", t.id()));
            }
        }
        return sugestoes;
    }

    static List<Recomendacao> validar(List<SugestaoDoModelo> sugestoes, List<TrechoDeDocumento> trechos,
                                      Map<Long, CursoDoCatalogo> cursos) {
        Map<String, TrechoDeDocumento> porId = trechos.stream()
                .collect(Collectors.toMap(TrechoDeDocumento::id, Function.identity(), (a, b) -> a));
        Set<Long> jaRecomendados = new HashSet<>();
        List<Recomendacao> recomendacoes = new ArrayList<>();
        for (SugestaoDoModelo s : sugestoes) {
            if (recomendacoes.size() == MAXIMO_DE_RECOMENDACOES) {
                break;
            }
            CursoDoCatalogo curso = cursos.get(s.cursoId());
            if (curso == null || !jaRecomendados.add(s.cursoId())) {
                continue; // inventado pelo LLM ou repetido
            }
            // a fonte precisa citar o curso; se o LLM apontou um documento errado, usa o primeiro que cita
            TrechoDeDocumento fonte = Optional.ofNullable(s.documentoId()).map(porId::get)
                    .filter(t -> t.cita(s.cursoId()))
                    .or(() -> trechos.stream().filter(t -> t.cita(s.cursoId())).findFirst())
                    .orElse(null);
            if (fonte == null) {
                jaRecomendados.remove(s.cursoId());
                continue; // nenhum documento recuperado sustenta este curso
            }
            recomendacoes.add(new Recomendacao(curso.id(), curso.titulo(), s.justificativa(), fonte.id(), fonte.fonte()));
        }
        return recomendacoes;
    }
}
