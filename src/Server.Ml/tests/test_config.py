import importlib

import pytest

import app.config as config


@pytest.fixture(autouse=True)
def _restore_config():
    # Settings are read at import: put the module back as the real environment
    # has it, so later tests don't see this file's variables.
    yield
    importlib.reload(config)


def _reload(monkeypatch, **env):
    for name in ("ONNX_PROVIDERS", "FACE_ONNX_PROVIDERS", "TEXT_ONNX_PROVIDERS"):
        monkeypatch.delenv(name, raising=False)
    for name, value in env.items():
        monkeypatch.setenv(name, value)
    return importlib.reload(config)


def test_empty_task_providers_fall_back_to_the_global_ones(monkeypatch):
    # The compose passes every per-task variable as ${VAR:-}: one the .env
    # doesn't set arrives empty and must not leave the task without providers.
    cfg = _reload(
        monkeypatch,
        ONNX_PROVIDERS="CUDAExecutionProvider,CPUExecutionProvider",
        FACE_ONNX_PROVIDERS="",
    )
    assert cfg.FaceSettings().providers == "CUDAExecutionProvider,CPUExecutionProvider"


def test_an_empty_global_falls_back_to_cpu(monkeypatch):
    cfg = _reload(monkeypatch, ONNX_PROVIDERS="", FACE_ONNX_PROVIDERS="")
    assert cfg.FaceSettings().providers == "CPUExecutionProvider"


def test_a_task_variable_overrides_the_global_one(monkeypatch):
    cfg = _reload(
        monkeypatch,
        ONNX_PROVIDERS="CUDAExecutionProvider,CPUExecutionProvider",
        TEXT_ONNX_PROVIDERS="CPUExecutionProvider",
    )
    assert cfg.TextSettings().providers == "CPUExecutionProvider"
    assert cfg.FaceSettings().providers == "CUDAExecutionProvider,CPUExecutionProvider"
