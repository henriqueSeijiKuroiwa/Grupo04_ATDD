"""ml-service — API de inferência do RF02 (FastAPI).

RNF01: o modelo fica em MEMÓRIA; a requisição nunca treina. Quando o worker do
RF05 grava uma nova versão no volume compartilhado, a API recarrega o arquivo
(verificação barata de mtime) sem reiniciar.
"""
from __future__ import annotations

import os
import threading
from pathlib import Path

from fastapi import FastAPI
from pydantic import BaseModel, Field

from app import modelo as m


class GerenciadorDeModelo:
    """Mantém o modelo em memória e recarrega quando o arquivo muda."""

    def __init__(self, caminho: Path):
        self.caminho = Path(caminho)
        self._trava = threading.Lock()
        self._modelo = m.carregar_ou_treinar(self.caminho)
        self._mtime = self.caminho.stat().st_mtime

    def atual(self) -> m.ModeloTreinado:
        try:
            mtime = self.caminho.stat().st_mtime
        except FileNotFoundError:
            return self._modelo  # volume limpo no meio da execução: segue com o que está em memória
        if mtime != self._mtime:
            with self._trava:
                if mtime != self._mtime:
                    self._modelo = m.carregar(self.caminho)
                    self._mtime = mtime
        return self._modelo


class PerfilDeCompetencia(BaseModel):
    anos_experiencia: float = Field(ge=0, le=60)
    horas_estudo_semana: float = Field(ge=0, le=100)
    cursos_concluidos: int = Field(ge=0, le=1000)
    media_notas: float = Field(ge=0, le=10)


def criar_app(caminho_modelo: Path | None = None) -> FastAPI:
    gerenciador = GerenciadorDeModelo(caminho_modelo or Path(os.getenv("MODEL_PATH", str(m.CAMINHO_PADRAO))))
    app = FastAPI(title="ml-service — classificação de competência (RF02)")

    @app.get("/health")
    def health():
        return {"status": "ok", "versao_modelo": gerenciador.atual().versao}

    @app.get("/modelo")
    def modelo_info():
        return gerenciador.atual().info()

    @app.post("/predict")
    def predict(perfil: PerfilDeCompetencia):
        valores = [getattr(perfil, f) for f in m.FEATURES]
        return m.classificar(gerenciador.atual(), valores)

    return app
# Execução: uvicorn app.api:criar_app --factory (ver Dockerfile)
