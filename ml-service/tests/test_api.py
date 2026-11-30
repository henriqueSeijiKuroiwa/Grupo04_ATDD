import os
import time

import pytest
from fastapi.testclient import TestClient

from app import modelo as m
from app.api import criar_app

PERFIL = {"anos_experiencia": 3, "horas_estudo_semana": 6, "cursos_concluidos": 4, "media_notas": 7.5}


@pytest.fixture
def caminho(tmp_path):
    return tmp_path / "competencia.joblib"


@pytest.fixture
def client(caminho):
    return TestClient(criar_app(caminho))


def test_health_informa_versao_do_modelo(client):
    resposta = client.get("/health")
    assert resposta.status_code == 200
    assert resposta.json() == {"status": "ok", "versao_modelo": 1}


def test_predict_retorna_nivel_probabilidade_e_versao(client):
    resposta = client.post("/predict", json=PERFIL)
    assert resposta.status_code == 200
    corpo = resposta.json()
    assert corpo["nivel"] in m.NIVEIS
    assert 0 < corpo["probabilidade"] <= 1
    assert set(corpo["probabilidades"]) == set(m.NIVEIS)
    assert corpo["versao_modelo"] == 1


@pytest.mark.parametrize("campo,valor", [("media_notas", 11), ("anos_experiencia", -1), ("cursos_concluidos", "x")])
def test_predict_valida_entrada(client, campo, valor):
    resposta = client.post("/predict", json={**PERFIL, campo: valor})
    assert resposta.status_code == 422


def test_predict_rejeita_campo_ausente(client):
    sem_media = {k: v for k, v in PERFIL.items() if k != "media_notas"}
    assert client.post("/predict", json=sem_media).status_code == 422


def test_modelo_expoe_metadados(client):
    info = client.get("/modelo").json()
    assert info["versao"] == 1
    assert info["algoritmo"] == "regressao-logistica"


def test_recarrega_quando_worker_grava_nova_versao(client, caminho):
    """RF05 → RF02: o worker grava a versão 2 no volume e a API passa a usá-la sem reiniciar."""
    assert client.post("/predict", json=PERFIL).json()["versao_modelo"] == 1

    m.salvar(m.treinar(versao=2), caminho)
    # garante mtime diferente mesmo em sistemas de arquivos com resolução de 1 s
    futuro = time.time() + 5
    os.utime(caminho, (futuro, futuro))

    assert client.post("/predict", json=PERFIL).json()["versao_modelo"] == 2
    assert client.get("/health").json()["versao_modelo"] == 2


def test_segue_com_modelo_em_memoria_se_arquivo_sumir(client, caminho):
    caminho.unlink()
    assert client.post("/predict", json=PERFIL).status_code == 200


def test_inferencia_e_rapida(client):
    """RNF01: sem treino na requisição, cada inferência leva milissegundos."""
    client.post("/predict", json=PERFIL)
    inicio = time.perf_counter()
    for _ in range(50):
        client.post("/predict", json=PERFIL)
    media_ms = (time.perf_counter() - inicio) / 50 * 1000
    assert media_ms < 100
