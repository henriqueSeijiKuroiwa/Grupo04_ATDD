package com.facens.grupo04_atdd.ia.orientacao.application.port.out;

import com.facens.grupo04_atdd.ia.orientacao.domain.TrechoDeDocumento;

import java.util.List;

/** Porta de saída para a recuperação documental (knowledge-service). */
public interface BuscaDocumentos {

    List<TrechoDeDocumento> buscar(String consulta, int quantidade);
}
