#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
# 2.0.0: prove in Java semplice delle due classi senza Android (tasti del volante e apertura dalla barra).
# Uso: cd MG4Clima && ./prove/prove.sh   (serve solo un JDK)
set -e
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
javac -encoding UTF-8 -d "$OUT" \
  app/java/com/mg4/clima/TastiVolante.java app/java/com/mg4/clima/ZonaBarra.java app/java/com/mg4/clima/GestoChiusura.java \
  prove/ProveTasti.java prove/ProveBarra.java prove/ProveSwipe.java
java -cp "$OUT" com.mg4.clima.ProveTasti
java -cp "$OUT" com.mg4.clima.ProveBarra
java -cp "$OUT" com.mg4.clima.ProveSwipe
