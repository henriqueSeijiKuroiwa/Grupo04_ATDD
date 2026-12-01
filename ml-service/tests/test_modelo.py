import pytest

from app import modelo as m


def test_treino_e_deterministico_e_tem_boa_acuracia_nos_dados_sinteticos():
    a = m.treinar(versao=1)
    b = m.treinar(versao=1)
    assert a.acuracia == b.acuracia
    assert a.acuracia > 0.85
    assert set(a.pipeline.classes_) == set(m.NIVEIS)


def test_classifica_extremos_corretamente():
    modelo = m.treinar()
    assert m.classificar(modelo, [0, 0, 0, 2])["nivel"] == "iniciante"
    assert m.classificar(modelo, [20, 25, 25, 9.5])["nivel"] == "avancado"


def test_resultado_tem_probabilidades_que_somam_um():
    resultado = m.classificar(m.treinar(versao=7), [5, 10, 8, 7])
    assert resultado["versao_modelo"] == 7
    assert abs(sum(resultado["probabilidades"].values()) - 1) < 0.01
    assert resultado["probabilidade"] == max(resultado["probabilidades"].values())


def test_rejeita_poucas_amostras():
    with pytest.raises(ValueError):
        m.treinar(amostras=10)


def test_salvar_e_carregar_preserva_versao(tmp_path):
    caminho = tmp_path / "sub" / "modelo.joblib"
    m.salvar(m.treinar(versao=3), caminho)
    assert m.carregar(caminho).versao == 3
    assert not list(caminho.parent.glob("*.tmp")), "não deve sobrar arquivo temporário"


def test_carregar_ou_treinar_cria_versao_1_quando_volume_vazio(tmp_path):
    caminho = tmp_path / "modelo.joblib"
    assert m.carregar_ou_treinar(caminho).versao == 1
    assert caminho.exists()
    m.salvar(m.treinar(versao=2), caminho)
    assert m.carregar_ou_treinar(caminho).versao == 2, "não deve retreinar se já existe modelo"


def test_info_descreve_o_modelo():
    info = m.treinar(versao=4).info()
    assert info["versao"] == 4
    assert info["dados"] == "sinteticos"
    assert 0 < info["acuracia_validacao"] <= 1
