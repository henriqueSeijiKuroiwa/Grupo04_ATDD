package com.facens.grupo04_atdd.ia.orientacao.domain;

import java.util.List;

public record ResultadoDaRecomendacao(ModoDeRecomendacao modo, String nivel, List<Recomendacao> recomendacoes,
                                      List<TrechoDeDocumento> fontesConsultadas, String aviso) {
}
