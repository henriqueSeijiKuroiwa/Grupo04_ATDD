"""Modelo de classificação de competência (RF02) — treino, persistência e carga.

Usado pela API (inferência, RF02) e pelo worker (retreinamento assíncrono, RF05).
Os dados são SINTÉTICOS, gerados com semente fixa: servem para fins didáticos,
não há alegação de acurácia em dados reais.
"""
from __future__ import annotations

import os
import tempfile
from dataclasses import dataclass
from datetime import datetime, timezone
from pathlib import Path

import joblib
import numpy as np
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import train_test_split
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler

FEATURES = ["anos_experiencia", "horas_estudo_semana", "cursos_concluidos", "media_notas"]
NIVEIS = ["iniciante", "intermediario", "avancado"]
CAMINHO_PADRAO = Path(os.getenv("MODEL_PATH", "/models/competencia.joblib"))

# Limiares do rótulo sintético (≈35% iniciante, 40% intermediário, 25% avançado)
LIMIAR_INTERMEDIARIO = 33.0
LIMIAR_AVANCADO = 46.0


@dataclass(frozen=True)
class ModeloTreinado:
    pipeline: object
    versao: int
    treinado_em: str
    amostras: int
    acuracia: float

    def info(self) -> dict:
        return {
            "versao": self.versao,
            "treinado_em": self.treinado_em,
            "amostras": self.amostras,
            "acuracia_validacao": round(self.acuracia, 4),
            "algoritmo": "regressao-logistica",
            "dados": "sinteticos",
        }


def gerar_dados(amostras: int, semente: int) -> tuple[np.ndarray, np.ndarray]:
    """Gera colaboradores sintéticos e o nível esperado de cada um."""
    rng = np.random.default_rng(semente)
    anos = rng.uniform(0, 25, amostras)
    horas = rng.uniform(0, 30, amostras)
    cursos = rng.integers(0, 31, amostras)
    media = rng.uniform(0, 10, amostras)
    pontuacao = anos * 1.0 + horas * 0.4 + cursos * 0.8 + media * 1.5 + rng.normal(0, 2.0, amostras)
    rotulos = np.where(
        pontuacao < LIMIAR_INTERMEDIARIO,
        "iniciante",
        np.where(pontuacao < LIMIAR_AVANCADO, "intermediario", "avancado"),
    )
    return np.column_stack([anos, horas, cursos, media]), rotulos


def treinar(versao: int = 1, amostras: int = 3000, semente: int = 42) -> ModeloTreinado:
    """Treina uma regressão logística (com padronização) e mede a acurácia em validação."""
    if amostras < 100:
        raise ValueError("São necessárias pelo menos 100 amostras para treinar.")
    x, y = gerar_dados(amostras, semente)
    x_treino, x_val, y_treino, y_val = train_test_split(x, y, test_size=0.2, random_state=semente, stratify=y)
    pipeline = make_pipeline(StandardScaler(), LogisticRegression(max_iter=1000, random_state=semente))
    pipeline.fit(x_treino, y_treino)
    acuracia = float(pipeline.score(x_val, y_val))
    return ModeloTreinado(
        pipeline=pipeline,
        versao=versao,
        treinado_em=datetime.now(timezone.utc).isoformat(timespec="seconds"),
        amostras=amostras,
        acuracia=acuracia,
    )


def salvar(modelo: ModeloTreinado, caminho: Path = CAMINHO_PADRAO) -> None:
    """Grava de forma atômica (arquivo temporário + rename): a API nunca lê um arquivo pela metade."""
    caminho = Path(caminho)
    caminho.parent.mkdir(parents=True, exist_ok=True)
    fd, temporario = tempfile.mkstemp(dir=caminho.parent, suffix=".tmp")
    os.close(fd)
    try:
        joblib.dump(modelo, temporario)
        os.replace(temporario, caminho)
    finally:
        if os.path.exists(temporario):
            os.remove(temporario)


def carregar(caminho: Path = CAMINHO_PADRAO) -> ModeloTreinado:
    return joblib.load(Path(caminho))


def carregar_ou_treinar(caminho: Path = CAMINHO_PADRAO) -> ModeloTreinado:
    """Na primeira subida não há modelo no volume: treina a versão 1 e salva."""
    caminho = Path(caminho)
    if caminho.exists():
        return carregar(caminho)
    modelo = treinar(versao=1)
    salvar(modelo, caminho)
    return modelo


def classificar(modelo: ModeloTreinado, valores: list[float]) -> dict:
    linha = np.array([valores], dtype=float)
    probabilidades = modelo.pipeline.predict_proba(linha)[0]
    classes = [str(c) for c in modelo.pipeline.classes_]
    por_classe = {c: round(float(p), 4) for c, p in zip(classes, probabilidades)}
    nivel = max(por_classe, key=por_classe.get)
    return {
        "nivel": nivel,
        "probabilidade": por_classe[nivel],
        "probabilidades": por_classe,
        "versao_modelo": modelo.versao,
    }
