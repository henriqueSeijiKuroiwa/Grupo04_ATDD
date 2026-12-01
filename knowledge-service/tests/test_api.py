import json

import pytest
from fastapi.testclient import TestClient

from app.api import DOCUMENTOS_PADRAO, Indice, criar_app


@pytest.fixture
def client():
    return TestClient(criar_app())


def buscar(client, consulta, k=3):
    resposta = client.post("/search", json={"consulta": consulta, "k": k})
    assert resposta.status_code == 200
    return resposta.json()["resultados"]


def test_health_informa_quantidade_de_documentos(client):
    assert client.get("/health").json() == {"status": "ok", "documentos": 10}


def test_consulta_sobre_docker_traz_trilha_devops_primeiro(client):
    resultados = buscar(client, "pipeline docker entrega contínua")
    assert resultados[0]["id"] == "DOC-05"
    assert resultados[0]["cursos"] == [3]
    assert resultados[0]["fonte"].startswith("Catálogo de Trilhas")


def test_busca_ignora_acentos(client):
    com = [r["id"] for r in buscar(client, "eletrônica embarcados")]
    sem = [r["id"] for r in buscar(client, "eletronica embarcados")]
    assert com == sem
    assert com[0] == "DOC-07"


def test_politica_por_nivel_tem_um_documento_por_nivel(client):
    assert buscar(client, "colaboradores intermediários")[0]["id"] == "DOC-09"
    assert buscar(client, "colaboradores iniciantes")[0]["id"] == "DOC-02"


def test_resultados_ordenados_por_score_e_limitados_a_k(client):
    resultados = buscar(client, "curso iniciante nível", k=2)
    assert len(resultados) == 2
    assert resultados[0]["score"] >= resultados[1]["score"]


def test_consulta_sem_relacao_nao_devolve_nada(client):
    assert buscar(client, "xyzw qwerty") == []


@pytest.mark.parametrize("corpo", [{"consulta": "a"}, {"consulta": "docker", "k": 0}, {"consulta": "docker", "k": 11}, {}])
def test_valida_entrada(client, corpo):
    assert client.post("/search", json=corpo).status_code == 422


def test_todos_os_documentos_citam_apenas_cursos_do_catalogo():
    """Os IDs 1..5 são os cursos do data.sql do core-service."""
    documentos = json.loads(DOCUMENTOS_PADRAO.read_text(encoding="utf-8"))
    for d in documentos:
        assert set(d["cursos"]) <= {1, 2, 3, 4, 5}, d["id"]
        assert {"id", "titulo", "fonte", "texto", "cursos"} <= set(d)


def test_indice_vazio_e_rejeitado():
    with pytest.raises(ValueError):
        Indice([])
