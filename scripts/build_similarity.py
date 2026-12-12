#!/usr/bin/env python3
"""Build a compact per-video nearest-neighbour index from HackerTube embeddings."""
import json
import sys
import zipfile
from pathlib import Path

import numpy as np

archive = Path(sys.argv[1])
output = Path(sys.argv[2])
with zipfile.ZipFile(archive) as zf:
    ids_name = next(n for n in zf.namelist() if n.endswith("embedding_ids.json"))
    matrix_name = next(n for n in zf.namelist() if n.endswith("embeddings.npy"))
    ids_raw = json.loads(zf.read(ids_name))
    if isinstance(ids_raw, dict):
        ids = ids_raw.get("ids") or ids_raw.get("video_ids") or list(ids_raw.values())
    else:
        ids = ids_raw
    vectors = np.load(zf.open(matrix_name), allow_pickle=False)

if vectors.ndim != 2 or vectors.shape[1] != 384:
    raise SystemExit(f"Expected an Nx384 embedding matrix, got {vectors.shape}")
if len(ids) != vectors.shape[0]:
    raise SystemExit(f"Embedding ID count {len(ids)} does not match rows {vectors.shape[0]}")

vectors = vectors.astype(np.float32, copy=False)
norms = np.linalg.norm(vectors, axis=1, keepdims=True)
vectors = vectors / np.maximum(norms, 1e-12)
output.parent.mkdir(parents=True, exist_ok=True)
with output.open("w", encoding="utf-8") as out:
    block = 128
    for start in range(0, len(ids), block):
        similarities = vectors[start:start + block] @ vectors.T
        for local, row in enumerate(similarities):
            source = start + local
            row[source] = -1.0
            best = np.argpartition(row, -9)[-9:]
            best = best[np.argsort(row[best])[::-1]]
            related = [
                {"vid": str(ids[idx]), "similarity": round(float(row[idx]), 6)}
                for idx in best if row[idx] > 0
            ][:8]
            out.write(json.dumps({"vid": str(ids[source]), "related": related}, separators=(",", ":")) + "\n")
print(f"Generated neighbours for {len(ids)} videos at {output}")
