# MG4 Clima — regole del progetto

## Che cos'è
- MG4 Clima è un'**unica app** per i software SWI68, SWI69, SWI132, SWI133 e per il modello del mercato turco DBI68
  (riconosciuto come SWI68). Il modello viene riconosciuto in automatico (`Model.java`).
- Sostituisce l'app clima originale **solo dopo la verifica automatica** (`AutoTest.java`) riuscita sulla versione
  dell'app clima di quell'auto. Se la verifica non c'è o non riesce, resta l'app originale e il clima funziona come prima.
- In `releases/latest.json` l'APK sta dentro l'oggetto `"MG4Clima"`, con i campi `version`, `apk`, `size`, `sha256`
  e `notes`.

## Come rispondere
- Rispondere sempre in italiano, in modo leggibile, con spiegazioni semplici.
- Se manca qualcosa (un file, un APK da analizzare, uno strumento), fermarsi e chiedere a Ernesto. Non inventare.

## Git e GitHub
- Niente va su GitHub (codice, APK, README, `releases/latest.json`) senza l'ok esplicito di Ernesto.
  Prima si consegna l'APK da provare, poi, solo dopo l'ok, si fa commit e push.
- Messaggio di commit sempre generico: `Aggiornamento`.
  Autore: `ernestomicco2026-cell <ernesto.micco@gmail.com>`.
  I dettagli delle modifiche vanno solo nel changelog del README.
- Le versioni fino alla 1.5.3 sono state ritirate (decisione di Ernesto): APK tolti da `releases/`, Release in bozza. Non rimetterle.
  Gli APK dalla 1.5.4 in poi e le loro Release non si toccano senza il suo ok.
  La Release su GitHub la crea da sola l'azione "Release automatica" (`.github/workflows/release-automatica.yml`)
  quando si pubblica `releases/latest.json`, cioè dopo l'ok di Ernesto: non crearla a mano.

## Codice di altri progetti
- Mai aprire, copiare o tradurre il codice di MG4 Control (SliDeeN), MG4Dash o MG4 Link (Skittle6938). Se serve una loro
  funzione, si descrive cosa deve fare e si scrive da zero.

## File segreti ed esclusi da git
- `tools/android.jar`, `tools/d8.jar`, `tools/apksig.jar`, `tools/log-token.txt` e ogni token sono esclusi da git
  (vedi `.gitignore`): mai committarli, mai stamparli, mai scriverli in file del repository.
- Il token dei log si prende da `tools/log-token.txt` oppure dalla variabile d'ambiente `MG4_LOG_TOKEN`.

## README
- Changelog in italiano e in inglese (sezioni "Versioni" e "Changelog").
- Solo numeri di versione, niente date.

## A ogni nuova versione
- Alzare `VERSION_CODE` e `VERSION_NAME` in `MG4Clima/version.properties`.
- In `releases/latest.json` aggiornare `version`, `apk`, `notes` e anche `size` e `sha256` del nuovo APK.
- Aggiornare il changelog del README (IT + EN).

## Clima originale e grafica
- L'app clima originale deve continuare a funzionare: la sostituzione avviene solo dopo una verifica riuscita.
- La grafica resta come quella attuale (icone ISO, opzione delle scritte sui pulsanti).
- Se cambia qualcosa di visibile, aggiornare gli screenshot in `docs/`.

## Come compilare
```bash
cd MG4Clima && ./build.sh
```
- Serve Java (JDK 17 o più recente), `python3`, `zip`, `unzip`, `curl`.
- La versione viene letta da `MG4Clima/version.properties`.
- La cartella `tools/` è nella radice del repository (da `build.sh` è `../tools`); la chiave di firma va
  in `keys/platform.p12`, anche questa nella radice (esclusa da git).
- Se mancano `tools/android.jar` o `tools/d8.jar`, `build.sh` li scarica da dl.google.com
  (piattaforma Android API 28 `platform-28_r06` e R8/D8 8.5.35 da Google Maven) e controlla l'hash SHA-256.
  Se d8.jar non contiene la libreria di firma, scarica anche `tools/apksig.jar` (apksig 8.5.2, Google Maven).
  Se lo scaricamento non riesce, si ferma e dice quale file allegare.
- Se manca il token (né `tools/log-token.txt` né `MG4_LOG_TOKEN`), compila lo stesso ma avvisa
  che l'APK non invierà i log. Il sorgente generato col token viene cancellato subito dopo la compilazione.
- Passaggi: aapt2 (risorse) → javac (bytecode 8) → D8 → firma v1+v2 con `keys/platform.p12`.
- `keys/platform.p12` **NON sta nel repository** (decisione di Ernesto del 16/12, vale per tutti i progetti MG4): sta solo
  nell'Occorrente. Per compilare si copia da `ProgettiMG4/Launcher/SWI68/Occorrente/segreti/platform.p12` in `keys/`
  (esclusa da git). Mai committarla, mai generarne una nuova: con una firma diversa l'app non si aggiorna più.
- L'APK esce in `MG4Clima/build/MG4Clima-<VERSION_NAME>.apk` (la cartella `build/` è esclusa da git).
  Va copiato in `releases/` solo per una nuova versione, e solo con l'ok di Ernesto.

## Regole comuni con le altre app MG4 (dalla 2.0.3)
- Tema: se Settings.Global «mg4_tema» vale «giorno» o «notte» decide il launcher (osservatore, cambio subito); vuota o altro
  valore = scelta di Clima (con un launcher vecchio, che non scrive la chiave, come la 2.0.2). Regole in `TemaRegole`.
- Officina: c'è solo quella comune, Settings.Global «mg4_officina_fino» (ms UTC come testo; vuota, «0», testo o passata =
  spenta) e «mg4_officina_da». Clima la accende e la termina dal riquadro «Modalità officina (tutte le app MG4)»; in
  officina torna il clima originale, niente aggiornamenti, Novità o avvisi. Regole in `OfficinaRegole`.
- «Salta questa versione» di MG4 Store: Settings.Global «mg4_salta_com.mg4.clima»; gli obbligatori non si saltano (`SaltaRegole`).
- Prima dello sblocco nessuna lettura della memoria normale (CE): Store usa la memoria protetta; Settings.Global si legge sempre.

## Avvio prima dello sblocco (regola comune, dalla 2.0.4)
- Ogni accesso alla memoria normale (preferenze di sempre, getFilesDir, getCacheDir, memoria esterna, database) passa da
  `Sblocco.ce(contesto, "cosa")`; i lavori che la usano si registrano con `Sblocco.dopo(contesto, "nome", lavoro)` e partono
  una volta sola allo sblocco (ACTION_USER_UNLOCKED). Regole e conti in `AvvioRegole` (prove in `prove/ProveAvvio.java`).
- Punti che partono prima dello sblocco: BootReceiver, ClimaGuard (servizio di accessibilità), ProjectionZone, AttesaWifi,
  HomeRescue, ClimaActivity (l'applicazione è directBootAware). Nuovo codice in questi punti: solo memoria protetta o
  Settings.Global, il resto con `Sblocco`.
- Log: riga `clima.avvio: utente sbloccato …` (una per accensione) e `verifica.avvioBloccato`.
- Al banco `Versione204Test.Guardia` segna ogni accesso alla memoria normale con l'utente bloccato: deve restare vuoto.

## Zona della barra (dalla 2.0.4, issue #22)
- La zona sopra la barra serve solo se la barra SAIC si vede: decide `ZonaBarra` (elenco delle finestre, poi il segnale
  SYSTEM_UI_FLAG_FULLSCREEN della vista di controllo 1×1; se nessuno dei due funziona, zona come prima e riga nel log).
- Log `clima.proiezione: zona tolta / rimessa …` e `verifica.zonaBarra` (tocchi con la barra nascosta: devono essere 0).

## Licenza
- Licenza: GNU GPL-3.0 o successive (file `LICENSE`, paragrafo nel README, voce Licenza in Sistema, riga SPDX in cima
  ai file di codice): non toglierli. Il codice sorgente resta pubblico.
