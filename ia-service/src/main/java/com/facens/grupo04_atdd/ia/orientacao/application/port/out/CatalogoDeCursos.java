package com.facens.grupo04_atdd.ia.orientacao.application.port.out;

import com.facens.grupo04_atdd.ia.orientacao.domain.CursoDoCatalogo;

import java.util.List;

/** Porta de saída para o catálogo do core-service (fonte da verdade sobre quais cursos existem). */
public interface CatalogoDeCursos {

    List<CursoDoCatalogo> listar();
}
