package com.facens.grupo04_atdd.classificacao.application.port.out;

import com.facens.grupo04_atdd.classificacao.domain.PerfilDeCompetencia;
import com.facens.grupo04_atdd.classificacao.domain.ResultadoDoModelo;

/**
 * Porta de saída para o modelo de ML. O caso de uso não sabe se do outro lado
 * há FastAPI, HTTP ou timeout: isso é detalhe do adapter.
 *
 * @throws com.facens.grupo04_atdd.compartilhado.api.ServicoIndisponivelException
 *         se o modelo não responder dentro do orçamento de tempo (RNF01)
 */
public interface ClassificadorDeCompetencia {

    ResultadoDoModelo classificar(PerfilDeCompetencia perfil);
}
