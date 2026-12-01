"""ml-worker — consumidor RabbitMQ do RF05.

Consome ``ml.training.requests`` (publicadas pelo core-service), retreina o modelo
do RF02, grava a nova versão no volume compartilhado (o ml-service recarrega sozinho)
e publica o andamento em ``ml.training.results`` (EM_ANDAMENTO → CONCLUIDO | FALHOU),
que o core consome para atualizar o status no PostgreSQL.

Garantias: filas duráveis, mensagens persistentes (delivery_mode=2), prefetch 1 e
ACK MANUAL só depois de publicar o resultado. Se o worker cair no meio do treino, a
mensagem volta para a fila (não foi confirmada) e é processada de novo.
"""
from __future__ import annotations

import json
import logging
import os
import time
from pathlib import Path
from typing import Callable

from app import modelo as m

FILA_PEDIDOS = os.getenv("FILA_PEDIDOS", "ml.training.requests")
FILA_RESULTADOS = os.getenv("FILA_RESULTADOS", "ml.training.results")

log = logging.getLogger("ml-worker")

Publicar = Callable[[dict], None]


def proxima_versao(caminho: Path) -> int:
    try:
        return m.carregar(caminho).versao + 1
    except FileNotFoundError:
        return 1


def processar(corpo: bytes, publicar: Publicar, caminho: Path, atraso_segundos: float = 0.0) -> dict:
    """Processa um pedido e devolve o último resultado publicado.

    Nunca lança exceção: qualquer erro vira um resultado FALHOU (quando há jobId)
    para o usuário enxergar no front em vez de o pedido "sumir".
    """
    try:
        pedido = json.loads(corpo)
        job_id = pedido["jobId"]
    except (ValueError, KeyError, TypeError) as erro:
        log.error("Pedido ilegível descartado: %s (%s)", corpo[:200], erro)
        return {"status": "DESCARTADO"}

    publicar({"jobId": job_id, "status": "EM_ANDAMENTO"})
    try:
        amostras = int(pedido.get("amostras", 3000))
        if atraso_segundos > 0:
            # Só para a demonstração: deixa o EM_ANDAMENTO visível no front por alguns segundos
            time.sleep(atraso_segundos)
        versao = proxima_versao(caminho)
        treinado = m.treinar(versao=versao, amostras=amostras)
        m.salvar(treinado, caminho)
        resultado = {
            "jobId": job_id,
            "status": "CONCLUIDO",
            "versaoModelo": treinado.versao,
            "acuracia": round(treinado.acuracia, 4),
        }
        log.info("Job %s concluído: versão %s, acurácia %.4f", job_id, treinado.versao, treinado.acuracia)
    except Exception as erro:  # noqa: BLE001 — qualquer falha de treino vira FALHOU
        log.exception("Job %s falhou", job_id)
        resultado = {"jobId": job_id, "status": "FALHOU", "mensagem": str(erro)[:500]}
    publicar(resultado)
    return resultado


def criar_callback(caminho: Path, atraso_segundos: float):
    """Callback do pika: processa, publica os resultados e só então faz o ACK."""
    import pika

    propriedades = pika.BasicProperties(delivery_mode=2, content_type="application/json")

    def callback(canal, metodo, _props, corpo):
        def publicar(resultado: dict) -> None:
            canal.basic_publish(
                exchange="",
                routing_key=FILA_RESULTADOS,
                body=json.dumps(resultado).encode("utf-8"),
                properties=propriedades,
            )

        processar(corpo, publicar, caminho, atraso_segundos)
        canal.basic_ack(delivery_tag=metodo.delivery_tag)

    return callback


def conectar_e_consumir() -> None:
    import pika

    credenciais = pika.PlainCredentials(os.getenv("RABBIT_USER", "guest"), os.getenv("RABBIT_PASSWORD", "guest"))
    parametros = pika.ConnectionParameters(
        host=os.getenv("RABBIT_HOST", "localhost"),
        port=int(os.getenv("RABBIT_PORT", "5672")),
        credentials=credenciais,
        heartbeat=600,
    )
    caminho = Path(os.getenv("MODEL_PATH", str(m.CAMINHO_PADRAO)))
    atraso = float(os.getenv("ML_TREINO_ATRASO_SEGUNDOS", "0"))

    conexao = pika.BlockingConnection(parametros)
    canal = conexao.channel()
    canal.queue_declare(queue=FILA_PEDIDOS, durable=True)
    canal.queue_declare(queue=FILA_RESULTADOS, durable=True)
    canal.confirm_delivery()  # publicações de resultado confirmadas pelo broker
    canal.basic_qos(prefetch_count=1)  # um treino por vez
    canal.basic_consume(queue=FILA_PEDIDOS, on_message_callback=criar_callback(caminho, atraso), auto_ack=False)
    log.info("Aguardando pedidos em %s", FILA_PEDIDOS)
    canal.start_consuming()


def main() -> None:
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")
    while True:
        try:
            conectar_e_consumir()
        except KeyboardInterrupt:
            break
        except Exception as erro:  # noqa: BLE001 — broker fora: tenta de novo
            log.warning("RabbitMQ indisponível (%s); nova tentativa em 5 s", erro)
            time.sleep(5)


if __name__ == "__main__":
    main()
