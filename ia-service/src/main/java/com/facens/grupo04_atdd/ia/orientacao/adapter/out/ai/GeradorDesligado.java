package com.facens.grupo04_atdd.ia.orientacao.adapter.out.ai;

import com.facens.grupo04_atdd.ia.compartilhado.ServicoIndisponivelException;
import com.facens.grupo04_atdd.ia.orientacao.application.port.out.GeradorDeRecomendacao;
import com.facens.grupo04_atdd.ia.orientacao.domain.CursoDoCatalogo;
import com.facens.grupo04_atdd.ia.orientacao.domain.DadosDoColaborador;
import com.facens.grupo04_atdd.ia.orientacao.domain.SugestaoDoModelo;
import com.facens.grupo04_atdd.ia.orientacao.domain.TrechoDeDocumento;

import java.util.List;

/** Usado quando não há OPENAI_API_KEY: nenhuma chamada de rede é feita. */
public class GeradorDesligado implements GeradorDeRecomendacao {

    @Override
    public boolean disponivel() {
        return false;
    }

    @Override
    public List<SugestaoDoModelo> gerar(DadosDoColaborador colaborador, String objetivo,
                                        List<TrechoDeDocumento> trechos, List<CursoDoCatalogo> catalogo) {
        throw new ServicoIndisponivelException("IA generativa desligada: configure OPENAI_API_KEY.");
    }
}
