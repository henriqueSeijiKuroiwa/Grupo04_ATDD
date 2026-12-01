"""knowledge-service — recuperação de documentos institucionais para o RAG (RF03).

Indexa trilhas e políticas de formação com TF-IDF (sem acentos, unigramas e
bigramas) e devolve os trechos mais parecidos com a consulta. Cada documento
informa os IDs de curso do catálogo que ele cita, o que permite ao ia-service
citar a FONTE de cada recomendação e descartar cursos inexistentes.
"""
from __future__ import annotations

import json
from pathlib import Path

from fastapi import FastAPI
from pydantic import BaseModel, Field
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

DOCUMENTOS_PADRAO = Path(__file__).with_name("documentos.json")


class Consulta(BaseModel):
    consulta: str = Field(min_length=2, max_length=500)
    k: int = Field(default=3, ge=1, le=10)


class Indice:
    def __init__(self, documentos: list[dict]):
        if not documentos:
            raise ValueError("É preciso ao menos um documento para indexar")
        self.documentos = documentos
        self.vetorizador = TfidfVectorizer(ngram_range=(1, 2), strip_accents="unicode", lowercase=True)
        self.matriz = self.vetorizador.fit_transform([d["titulo"] + " " + d["texto"] for d in documentos])

    def buscar(self, consulta: str, k: int) -> list[dict]:
        pontuacoes = cosine_similarity(self.vetorizador.transform([consulta]), self.matriz)[0]
        ordem = pontuacoes.argsort()[::-1][:k]
        return [
            {
                "id": self.documentos[i]["id"],
                "titulo": self.documentos[i]["titulo"],
                "fonte": self.documentos[i]["fonte"],
                "cursos": self.documentos[i]["cursos"],
                "trecho": self.documentos[i]["texto"],
                "score": round(float(pontuacoes[i]), 4),
            }
            for i in ordem
            if pontuacoes[i] > 0
        ]


def criar_app(caminho_documentos: Path = DOCUMENTOS_PADRAO) -> FastAPI:
    indice = Indice(json.loads(Path(caminho_documentos).read_text(encoding="utf-8")))
    app = FastAPI(title="knowledge-service — documentos institucionais (RF03)")

    @app.get("/health")
    def health():
        return {"status": "ok", "documentos": len(indice.documentos)}

    @app.post("/search")
    def search(consulta: Consulta):
        return {"consulta": consulta.consulta, "resultados": indice.buscar(consulta.consulta, consulta.k)}

    return app
