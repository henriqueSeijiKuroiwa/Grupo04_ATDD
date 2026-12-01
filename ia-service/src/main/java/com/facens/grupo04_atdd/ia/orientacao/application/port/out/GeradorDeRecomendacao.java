package com.facens.grupo04_atdd.ia.orientacao.application.port.out;

import com.facens.grupo04_atdd.ia.orientacao.domain.CursoDoCatalogo;
import com.facens.grupo04_atdd.ia.orientacao.domain.DadosDoColaborador;
import com.facens.grupo04_atdd.ia.orientacao.domain.SugestaoDoModelo;
import com.facens.grupo04_atdd.ia.orientacao.domain.TrechoDeDocumento;

import java.util.List;

/** Porta de saída para o LLM (Spring AI). O caso de uso não sabe que é a OpenAI. */
public interface GeradorDeRecomendacao {

    /** false quando não há OPENAI_API_KEY: o caso de uso nem tenta chamar o LLM. */
    boolean disponivel();

    /** @throws com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException se o LLM falhar */
    List<SugestaoDoModelo> gerar(DadosDoColaborador colaborador, String objetivo,
                                 List<TrechoDeDocumento> trechos, List<CursoDoCatalogo> catalogo);
}
