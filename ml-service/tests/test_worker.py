import json
from types import SimpleNamespace
from unittest.mock import MagicMock

from app import modelo as m
from app import worker


def pedido(**extra):
    return json.dumps({"jobId": "job-1", "solicitanteId": 2, "amostras": 600, **extra}).encode()


def test_publica_em_andamento_e_depois_concluido_com_nova_versao(tmp_path):
    caminho = tmp_path / "competencia.joblib"
    m.salvar(m.treinar(versao=1), caminho)
    publicados = []

    resultado = worker.processar(pedido(), publicados.append, caminho)

    assert [p["status"] for p in publicados] == ["EM_ANDAMENTO", "CONCLUIDO"]
    assert resultado["versaoModelo"] == 2
    assert 0 < resultado["acuracia"] <= 1
    assert m.carregar(caminho).versao == 2, "a nova versão foi gravada no volume para o ml-service"


def test_primeiro_treino_sem_modelo_gera_versao_1(tmp_path):
    resultado = worker.processar(pedido(), lambda _: None, tmp_path / "novo.joblib")
    assert resultado["versaoModelo"] == 1


def test_erro_no_treino_publica_falhou_com_mensagem(tmp_path):
    publicados = []

    resultado = worker.processar(pedido(amostras=10), publicados.append, tmp_path / "x.joblib")

    assert [p["status"] for p in publicados] == ["EM_ANDAMENTO", "FALHOU"]
    assert "100 amostras" in resultado["mensagem"]


def test_pedido_ilegivel_e_descartado_sem_publicar(tmp_path):
    publicados = []
    for corpo in [b"nao e json", json.dumps({"sem": "jobId"}).encode(), b"[]"]:
        assert worker.processar(corpo, publicados.append, tmp_path / "x.joblib")["status"] == "DESCARTADO"
    assert publicados == []


def test_amostras_padrao_quando_nao_informadas(tmp_path, monkeypatch):
    chamadas = {}
    original = m.treinar

    def treinar_espiao(versao, amostras):
        chamadas["amostras"] = amostras
        return original(versao=versao, amostras=500)

    monkeypatch.setattr(m, "treinar", treinar_espiao)
    corpo = json.dumps({"jobId": "j"}).encode()
    worker.processar(corpo, lambda _: None, tmp_path / "x.joblib")
    assert chamadas["amostras"] == 3000


def test_callback_publica_resultados_persistentes_e_so_entao_faz_ack(tmp_path):
    canal = MagicMock()
    callback = worker.criar_callback(tmp_path / "competencia.joblib", 0)

    callback(canal, SimpleNamespace(delivery_tag=7), None, pedido())

    nomes = [c[0] for c in canal.method_calls]
    assert nomes == ["basic_publish", "basic_publish", "basic_ack"], "ACK manual só depois dos resultados"
    for chamada in canal.basic_publish.call_args_list:
        assert chamada.kwargs["routing_key"] == "ml.training.results"
        assert chamada.kwargs["properties"].delivery_mode == 2
        assert chamada.kwargs["properties"].content_type == "application/json"
    ultimo = json.loads(canal.basic_publish.call_args_list[-1].kwargs["body"])
    assert ultimo["status"] == "CONCLUIDO"
    canal.basic_ack.assert_called_once_with(delivery_tag=7)


def test_callback_faz_ack_de_pedido_ilegivel_para_nao_travar_a_fila(tmp_path):
    canal = MagicMock()
    worker.criar_callback(tmp_path / "x.joblib", 0)(canal, SimpleNamespace(delivery_tag=3), None, b"lixo")

    canal.basic_publish.assert_not_called()
    canal.basic_ack.assert_called_once_with(delivery_tag=3)
