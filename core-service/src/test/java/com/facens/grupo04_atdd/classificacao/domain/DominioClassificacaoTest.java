package com.facens.grupo04_atdd.classificacao.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class DominioClassificacaoTest {

    @ParameterizedTest
    @CsvSource({"iniciante, INICIANTE", "INTERMEDIARIO, INTERMEDIARIO", "' avancado ', AVANCADO"})
    void deveConverterRotuloDoModeloEmNivel(String codigo, NivelCompetencia esperado) {
        assertEquals(esperado, NivelCompetencia.doCodigo(codigo));
    }

    @Test
    void deveRejeitarRotuloDesconhecidoOuNulo() {
        assertThrows(IllegalArgumentException.class, () -> NivelCompetencia.doCodigo("expert"));
        assertThrows(IllegalArgumentException.class, () -> NivelCompetencia.doCodigo(null));
    }

    @Test
    void codigoDoNivelEhOMesmoDoModelo() {
        assertEquals("intermediario", NivelCompetencia.INTERMEDIARIO.codigo());
    }

    @Test
    void perfilValidoNasBordas() {
        assertDoesNotThrow(() -> new PerfilDeCompetencia(0, 0, 0, 0));
        assertDoesNotThrow(() -> new PerfilDeCompetencia(60, 100, 1000, 10));
    }

    @ParameterizedTest
    @CsvSource({"-1, 0, 0, 0", "0, 101, 0, 0", "0, 0, -1, 0", "0, 0, 0, 10.5", "NaN, 0, 0, 0"})
    void perfilForaDaFaixaEhRejeitado(double anos, double horas, int cursos, double media) {
        assertThrows(IllegalArgumentException.class, () -> new PerfilDeCompetencia(anos, horas, cursos, media));
    }
}
