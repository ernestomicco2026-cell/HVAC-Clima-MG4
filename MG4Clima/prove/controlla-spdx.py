#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
"""2.0.1: ogni file di codice del progetto ha in cima la riga SPDX della licenza.

Uso: python3 MG4Clima/prove/controlla-spdx.py   (dalla radice del repository o da qualsiasi cartella)
Finisce con «tutto a posto» e codice 0, altrimenti elenca i file senza la riga e finisce con codice 1.
"""
import os
import sys

RADICE = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ESTENSIONI = (".java", ".kt", ".py", ".sh")
RIGA = "SPDX-License-Identifier: GPL-3.0-or-later"

# Cartelle che non sono codice del progetto: generate dalla compilazione, git, strumenti scaricati.
# I file .yml delle azioni di GitHub (.github/workflows) sono configurazione, non codice: non servono la riga.
CARTELLE_ESCLUSE = {".git", "build", "out", "target", "node_modules"}
# File di terzi, che tengono la loro intestazione e la loro licenza. Oggi MG4 Clima non ne ha
# (il carattere Inter non è codice: compare nell'elenco della voce Licenza dell'app).
FILE_DI_TERZI = set()


def file_di_codice():
    for cartella, sotto, nomi in os.walk(RADICE):
        sotto[:] = [s for s in sotto if s not in CARTELLE_ESCLUSE]
        for n in nomi:
            p = os.path.relpath(os.path.join(cartella, n), RADICE)
            if (n.endswith(ESTENSIONI) or n == "build.sh") and p not in FILE_DI_TERZI:
                yield p


def ha_la_riga(p):
    with open(os.path.join(RADICE, p), encoding="utf-8") as f:
        inizio = [f.readline() for _ in range(3)]
    return any(RIGA in r for r in inizio)


def main():
    tutti = sorted(file_di_codice())
    mancano = [p for p in tutti if not ha_la_riga(p)]
    for p in mancano:
        print("senza la riga SPDX:", p)
    if mancano:
        print(f"{len(mancano)} file su {len(tutti)} senza la riga SPDX")
        return 1
    print(f"tutto a posto ({len(tutti)} file di codice con la riga SPDX)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
