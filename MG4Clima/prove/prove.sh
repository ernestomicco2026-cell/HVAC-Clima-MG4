#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
# Prove in Java semplice delle classi senza Android: tasti del volante, apertura dalla barra (2.0.0), swipe (2.0.1),
# testi, officina e novità (2.0.2), tema dalla chiave e «salta versione» (2.0.3).
# Uso: cd MG4Clima && ./prove/prove.sh   (serve solo un JDK)
set -e
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
javac -encoding UTF-8 -d "$OUT" \
  app/java/com/mg4/clima/TastiVolante.java app/java/com/mg4/clima/ZonaBarra.java app/java/com/mg4/clima/GestoChiusura.java \
  app/java/com/mg4/clima/Testi.java app/java/com/mg4/clima/OfficinaRegole.java app/java/com/mg4/clima/NovitaRegole.java \
  app/java/com/mg4/clima/TemaRegole.java app/java/com/mg4/clima/SaltaRegole.java app/java/com/mg4/clima/AvvioRegole.java \
  prove/ProveTasti.java prove/ProveBarra.java prove/ProveSwipe.java prove/ProveTesti.java prove/ProveOfficina.java prove/ProveNovita.java prove/ProveTema.java prove/ProveSalta.java prove/ProveAvvio.java
java -cp "$OUT" com.mg4.clima.ProveTasti
java -cp "$OUT" com.mg4.clima.ProveBarra
java -cp "$OUT" com.mg4.clima.ProveSwipe
java -cp "$OUT" com.mg4.clima.ProveTesti
java -cp "$OUT" com.mg4.clima.ProveOfficina
java -cp "$OUT" com.mg4.clima.ProveNovita
java -cp "$OUT" com.mg4.clima.ProveTema
java -cp "$OUT" com.mg4.clima.ProveSalta
java -cp "$OUT" com.mg4.clima.ProveAvvio
