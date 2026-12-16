# MG4 Clima — HVAC

<p align="center"><img src="docs/hero.png" alt="MG4 Clima per l'infotainment MG4 SWI68, SWI69, SWI132 e SWI133, tema notte e giorno (simulazione) · MG4 Clima for the MG4 SWI68, SWI69, SWI132 and SWI133 infotainment, night and day theme (mock-up)" width="100%"></p>

<p align="center">
<b>Schermata del clima in stile Tesla per l'infotainment MG4: SWI68, SWI69, SWI132 e SWI133</b><br>
<i>Tesla-style climate screen for the MG4 infotainment: SWI68, SWI69, SWI132 and SWI133</i>
</p>

<p align="center">
<a href="releases/MG4Clima-1.5.4.apk"><img alt="Scarica / Download 1.5.4" src="https://img.shields.io/badge/Scarica%20%2F%20Download-1.5.4-2ea44f?style=for-the-badge&logo=android&logoColor=white"></a>
<a href="https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT"><img alt="Sostieni il progetto con PayPal · Support the project with PayPal" src="https://img.shields.io/badge/Sostieni%20%2F%20Support-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white"></a>
</p>

<p align="center">
🇮🇹 <a href="#italiano">Italiano</a> · 🇬🇧 <a href="#english">English</a> ·
<a href="#quale-versione-installare--which-version-should-i-install">Quale versione? / Which version?</a> ·
<a href="#versioni">Novità</a> / <a href="#changelog">What's new</a>
</p>

> ⚠️ **Compatibilità / Compatibility:** **un unico APK** per **SWI68 SAIC 1.0+**, **SWI69 Color Radio**, **SWI132** e
> **SWI133**: il software dell'auto si riconosce da solo · **one APK** for **SWI68 SAIC 1.0+**, **SWI69 Color Radio**,
> **SWI132** and **SWI133**: the car software is detected by itself.
> Provato su **MG4 Luxury MY22 R69**; sugli altri software funziona grazie ai log degli utenti ·
> tested on **MG4 Luxury MY22 R69**; on the other software it works thanks to the users' logs.

> [!CAUTION]
> **Progetto amatoriale, sperimentale e non ufficiale**: non è affiliato né approvato da MG Motor o SAIC Motor. Comanda
> il climatizzatore e lavora accanto ai servizi di sistema dell'infotainment: installalo e usalo **a tuo rischio**, solo
> ad auto ferma e se sai come toglierlo. Può far decadere la garanzia dell'infotainment; nessuna responsabilità
> dell'autore per danni o problemi. I nomi MG / MG4 servono solo a indicare l'auto compatibile.
>
> **Hobby project, experimental and not official**: not affiliated with or endorsed by MG Motor or SAIC Motor. It
> controls the climate and works alongside the infotainment's system services: install and use it **at your own risk**,
> only with the car stopped and if you know how to remove it. It may void the infotainment warranty; no liability of the
> author for damage or problems. The MG / MG4 names only identify the compatible car.

---

## Schermate / Screenshots

<table>
<tr>
<td width="50%" valign="top"><img src="docs/giorno-scritte.png" alt="Tema giorno, con le scritte" width="100%"><br>
<sub>Tema <b>giorno</b> con le scritte (qui aria esterna) · <i><b>Day</b> theme with labels (here fresh air)</i></sub></td>
<td width="50%" valign="top"><img src="docs/notte-icone.png" alt="Solo icone" width="100%"><br>
<sub><b>Solo icone</b>, più grandi, come nella home del launcher (qui ricircolo automatico) · <i><b>Icons only</b>, larger, like the launcher home (here automatic recirculation)</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/realistico.png" alt="Cruscotto realistico" width="100%"><br>
<sub>Cruscotto <b>realistico</b> (foto di una MG4): AUTO media, l'aria arancione riscalda · <i><b>Realistic</b> dashboard (photo of an MG4): AUTO medium, orange air is heating</i></sub></td>
<td width="50%" valign="top"><img src="docs/raffresca.png" alt="Raffresca" width="100%"><br>
<sub><b>Raffresca</b>: 19° impostati con 29° fuori, l'aria diventa azzurra · <i><b>Cooling</b>: 19° set with 29° outside, the air turns blue</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/swi68-inverno.png" alt="Inverno" width="100%"><br>
<sub><b>Inverno</b>: parabrezza, lunotto, sedile e volante riscaldati · <i><b>Winter</b>: windscreen, rear window, heated seat and wheel</i></sub></td>
<td width="50%" valign="top"><img src="docs/swi69-swi132.png" alt="SWI69 / SWI132" width="100%"><br>
<sub><b>SWI69 / SWI132</b>: senza sedili e volante riscaldati · <i><b>SWI69 / SWI132</b>: no heated seats or wheel</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/swi68-guida-destra.png" alt="Guida a destra" width="100%"><br>
<sub><b>Guida a destra</b>: comandi e cruscotto dal lato del guidatore · <i><b>Right-hand drive</b>: controls and dashboard on the driver's side</i></sub></td>
<td width="50%" valign="top"><img src="docs/swi68-auto-spenta.png" alt="Auto spenta" width="100%"><br>
<sub><b>Auto spenta</b>: la schermata mostra solo lo stato · <i><b>Car off</b>: the screen only shows the state</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/comandi-destra-notte.png" alt="Comandi a destra" width="100%"><br>
<sub><b>Comandi a destra</b> con la guida a sinistra · <i><b>Controls on the right</b> with left-hand drive</i></sub></td>
<td width="50%" valign="top"><img src="docs/guida-destra-comandi-sinistra-giorno.png" alt="Comandi a sinistra con la guida a destra" width="100%"><br>
<sub><b>Comandi a sinistra</b> con la guida a destra · <i><b>Controls on the left</b> with right-hand drive</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/sbrinamento-rapido-giorno.png" alt="Tasto Sbrinamento rapido" width="100%"><br>
<sub><b>Sbrinamento rapido</b> (tasto «Rapido») · <i><b>Quick defrost</b> ("Quick" button)</i></sub></td>
<td width="50%" valign="top"><img src="docs/sbrinamento-rapido-acceso-notte.png" alt="Sbrinamento rapido acceso" width="100%"><br>
<sub><b>Sbrinamento rapido acceso</b>, minuti che mancano · <i><b>Quick defrost on</b>, minutes left</i></sub></td>
</tr>
</table>

<sub>Simulazioni della grafica: i valori sono di esempio · Design mock-ups: values are examples.</sub>

> 🏠 **Con [MG4 Launcher](https://github.com/ernestomicco2026-cell/Mg4-Launcher-SWI68)** il tasto del clima della home apre direttamente MG4 Clima.
>
> 🏠 **With [MG4 Launcher](https://github.com/ernestomicco2026-cell/Mg4-Launcher-SWI68)** the home's climate button opens MG4 Clima directly.

---

## Quale versione installare? / Which version should I install?

C'è **un solo APK per tutte le MG4**: MG4 Clima riconosce da sola il software dell'auto (dal nome del software o dalle
app di sistema). Se serve, il modello si può scegliere a mano nelle impostazioni.

| Software dell'auto | Auto | Clima originale | Note |
|---|---|---|---|
| **SWI68 SAIC 1.0+** (anche SWI165, SWI167, DBI68) | MG4 | app clima + pannello di sistema | sedili e volante riscaldati, temperatura 17–33 (LO/HI) |
| **SWI69 Color Radio** (anche SWI131) | MG4 MY23 | app clima | temperatura 16–30 (LO/HI) |
| **SWI132** | MG4 MY24 | app clima | come la SWI69 |
| **SWI133** | MG4 Luxury MY24 | pannello di sistema | si apre dal launcher o dall'elenco app |

File: `MG4Clima-X.Y.Z.apk` nella cartella [`releases/`](releases/), dove restano anche le versioni precedenti.

**Come sapere quale software hai:** con il computer collegato all'auto
`adb shell getprop ro.build.mt2712.version` → l'inizio dice il software: `SWI68-…`, `SWI69-…`, `SWI132-…` o `SWI133-…`.
In MG4 Clima: **Impostazioni**, il modello è scritto sotto il titolo.

There is **one APK for every MG4**: MG4 Clima detects the car software by itself (from the software name or the system
apps); if needed the model can be chosen by hand in the settings. Check your software with
`adb shell getprop ro.build.mt2712.version` (it starts with `SWI68-`, `SWI69-`, `SWI132-` or `SWI133-`).

---

## Video recensione / Video review

<a href="https://www.youtube.com/watch?v=AvaCQh5QNcQ"><img width="640" alt="Video recensione di MG4 Clima su YouTube · MG4 Clima video review on YouTube" src="https://img.youtube.com/vi/AvaCQh5QNcQ/hqdefault.jpg" /></a>

**[E il climatizzatore diventa in stile Tesla](https://www.youtube.com/watch?v=AvaCQh5QNcQ)**, la recensione di Ciro "Kankunen" Cunato su YouTube (in italiano). Grazie! ·
MG4 Clima review by Ciro "Kankunen" Cunato on YouTube (in Italian). Thank you!

---

## Italiano

Schermata del climatizzatore in stile Tesla per l'infotainment della **MG4** (EH32, Android Automotive 9), un'unica app
per **SWI68, SWI69, SWI132 e SWI133**. Si apre al posto dell'app clima originale, che **non viene modificata**: se
MG4 Clima viene tolta o va in crash, il clima originale funziona come sempre. Comanda il clima con gli stessi servizi
dell'auto e gli stessi comandi dell'app originale: premere un tasto di MG4 Clima è come premere quello originale.

**Indice:** [Cosa fa](#cosa-fa) · [Joystick del volante](#joystick-del-volante) · [Verifica dell'app clima originale](#verifica-dellapp-clima-originale) · [Installazione](#installazione) · [Aggiornamenti](#aggiornamenti) · [Tornare al clima originale](#tornare-al-clima-originale) · [Comandi utili](#comandi-utili) · [Segnalare un problema](#segnalare-un-problema) · [Sostieni il progetto](#sostieni-il-progetto) · [Versioni](#versioni)

### Cosa fa

- **Cruscotto della MG4 stilizzato** al centro: volante, quadro strumenti, schermo centrale, console e le **quattro
  bocchette**. Si vede **dove va l'aria** (viso, piedi, parabrezza), con flussi più lunghi quando la ventola gira più
  forte, **arancione** quando riscalda e **azzurra** quando raffresca. Cruscotto **disegnato** o **realistico** (foto di
  una MG4), da scegliere nelle impostazioni.
- **Dal lato del guidatore**: accensione, temperatura un grado alla volta fino a **LO** e **HI**, ventola (OFF / 1…11 /
  A = automatica; da AUTO riparte dall'ultima velocità; come nell'originale, "ventola −" alla velocità minima spegne il
  clima e "ventola +" a clima spento lo riaccende). Con la guida a destra la schermata si specchia. I comandi possono
  anche stare dall'altra parte: Impostazioni › Schermata › «Lato dei comandi» (Segui la guida / Sinistra / Destra).
  Con la guida a destra i sedili guidatore e passeggero si invertono da soli (Sedili: Automatico / Normali / Invertiti).
- **Pulsanti in basso**, con le **icone dei tasti fisici dell'auto** (stile ISO): AUTO (con l'intensità bassa / media /
  alta), A/C, ECO, aria al vetro / al viso / ai piedi (combinabili come nell'originale), **ricircolo** (un'icona per stato:
  interno, aria esterna, automatico), parabrezza e lunotto (facoltativi: l'auto ha già i tasti), volante e sedili
  riscaldati a 3 livelli (solo dove ci sono).
- **Stato a colpo d'occhio**: un pulsante acceso diventa **pieno**, come nella home del launcher, con l'icona più grande;
  A/C acceso è in **blu**, i riscaldamenti in **arancio**; con l'auto spenta i pulsanti sono attenuati.
- **Colori e tema come il launcher MG4**: stessa tavolozza, di notte grigi neutri. Il tema giorno/notte segue quello del
  launcher; dove il sistema resta fisso su "notte", MG4 Clima usa alba e tramonto come il launcher. Con **Mostra le scritte sui
  pulsanti** spento restano solo icone più grandi, come nella home del launcher.
- **Joystick del volante**: con MG4 Clima aperta il joystick destro comanda solo il clima (vedi sotto).
- **Apertura rapida**: quando l'app clima originale si apre, una schermata già pronta la copre subito mentre MG4 Clima si
  apre. Con MG4 Launcher il tasto del clima apre direttamente MG4 Clima.
- **Clima durante Android Auto e CarPlay** (opzione, spenta di default): con la proiezione davanti, un tocco al centro
  della barra in alto apre MG4 Clima (durante la proiezione il sistema non apre il suo clima). Chiudendo MG4 Clima si
  torna ad Android Auto o CarPlay, se l'avevi aperto da lì.
- **Chiudi da solo dopo** (opzione, Mai di default): MG4 Clima si chiude dopo 10, 20, 30 o 60 secondi senza tocchi né
  tasti del joystick e torna dove l'avevi aperto.
- **Pannello clima di sistema** (SWI68 e SWI133): quando l'auto lo apre all'accensione del clima o col tasto fisico,
  MG4 Clima lo richiude subito (si può lasciare).
- **Chiusura** col tasto ✕, con uno swipe verticale (anche dal bordo alto o basso dello schermo), toccando fuori dal
  pannello o col tasto indietro.
- **Clima automatico**: intensità di AUTO e "segui ECO" dell'app originale, letti e scritti nell'auto (dove ci sono).
- **Impostazioni** a pagina intera, con la grafica del launcher: Schermata (lato di guida, cruscotto, aria animata,
  scritte sui pulsanti, tasti parabrezza/lunotto, lingua), Clima automatico, Apertura del clima (sostituzione, swipe,
  joystick, apertura rapida, pannello di sistema), Versione e aggiornamenti, Auto e Strumenti (verifica, test, prova tasti
  del volante, modalità officina, diagnostica).
- **Tema giorno e notte** come il launcher, che segue quello dell'auto.
- **Lingue**: italiano, inglese, spagnolo, tedesco, portoghese, francese, turco e polacco, automatica come l'auto o
  scelta nelle impostazioni. Dopo ogni aggiornamento un popup **Novità** dice cosa è cambiato.

### Joystick del volante

Con **MG4 Clima aperta**, il **joystick destro** del volante comanda il clima:

| Tasto | Cosa fa |
|---|---|
| **Su / Giù** | temperatura + / − (tenendo premuto si ripete) |
| **Sinistra / Destra** | ventola − / + (tenendo premuto si ripete) |
| **OK** | accende il clima in AUTO, oppure lo spegne |

Sulla schermata si illumina il pulsante comandato. È pronto subito: non serve associare niente.

**I tasti comandano solo il clima** (dalla 1.4.1). MG4 Clima prende il tasto **prima** che l'auto lo mandi alla musica,
con il suo servizio di accessibilità: volume e brano non cambiano mentre regoli il clima. È lo stesso metodo di
MG4 Control, provato in auto.

- I tasti si prendono **solo con MG4 Clima davanti**, e solo i 5 del joystick destro. Tutti gli altri tasti (telefono,
  voce, ★, tasti di sinistra e sotto lo schermo) funzionano sempre come prima.
- Appena esci da MG4 Clima, o se davanti va un'altra app, il joystick torna subito alla musica.
- Un tasto premuto con MG4 Clima aperta resta a MG4 Clima fino al rilascio, anche se intanto la chiudi.
- Se c'è un errore il tasto passa al sistema; se MG4 Clima va in crash il blocco sparisce con lei.
- Se su un'auto non si riesce a tenere i tasti, MG4 Clima se ne accorge da sola dopo qualche pressione. I comandi dal
  joystick restano attivi, ma nelle impostazioni c'è scritto che su quel software volume e brano possono cambiare
  insieme al clima.
- Se il joystick è nella **modalità clima dell'auto** (tasto ★ impostato su Clima nelle impostazioni del veicolo), il
  clima lo comanda già l'auto: MG4 Clima non manda comandi doppi e mostra solo lo stato.
- **Con un'altra app che usa il joystick** (per esempio MG4 Control): le impostazioni mostrano quale app è e consigliano
  di disattivare il joystick nell'altra app per usarlo con MG4 Clima.

Si accende e si spegne in **Impostazioni → Apertura del clima → Comandi dal joystick**. In **Strumenti → Prova tasti
del volante** si vedono i codici dei tasti e si può riassociare il joystick. Il joystick sinistro manda gli stessi
tasti del destro: si può controllare con **Prova**.

### Verifica dell'app clima originale

Ogni auto ha una sua versione dell'app clima originale (per esempio **HVAC.41131**). MG4 Clima la sostituisce solo
quando la versione è stata verificata; altrimenti lascia l'originale e il clima funziona come prima.

1. Ferma l'auto, con il freno di stazionamento, e spegni il clima.
2. Apri MG4 Clima: compare la richiesta di verifica. Oppure **Impostazioni → Strumenti → Verifica app clima**.
3. Conferma. La prova dura circa due minuti: accende e regola il clima, poi rimette tutto com'era.
4. Se riesce, da quel momento MG4 Clima sostituisce l'app originale. Se l'auto si muove la verifica si ferma e si può
   riprendere da dove era arrivata.

**LO** e **HI** sono quelli della tua auto: sulle SWI68, SWI133 e DBI68 MG4 Clima li legge dall'auto, e la verifica
controlla fin dove l'auto arriva davvero (il modello turco DBI68, per esempio, si ferma a 31). Sulle SWI69 e SWI132 il
servizio non li dice: la verifica prova i valori possibili e tiene quelli che l'auto rilegge correttamente. Se per LO o
HI non va nessun valore, si nasconde solo quello e la sostituzione resta possibile.

**Modalità officina** (Impostazioni → Strumenti): sospende la sostituzione per 1, 3 o 7 giorni, così in officina si vede
l'app originale. Alla scadenza torna tutto da solo.

### Installazione

Scarica l'APK dalla cartella [`releases/`](releases/), poi scegli uno dei due metodi.

**Metodo 1 — Da chiavetta USB (senza computer).** Serve poter aprire un file manager sull'infotainment.

1. Copia `MG4Clima-1.5.4.apk` su una chiavetta USB formattata **FAT32** o **exFAT**.
2. Inserisci la chiavetta, apri il file manager e tocca l'APK.
3. Se Android dice che non può installare app da questa fonte: tocca **Impostazioni**, attiva **Consenti da questa
   fonte** e torna indietro.
4. Tocca **Installa**.

**Metodo 2 — Con adb da computer.** Serve un computer con [adb](https://developer.android.com/tools/releases/platform-tools)
collegato all'auto. Il firmware MG può bloccare l'installazione normale delle app: l'opzione `-f` la permette.

```bash
adb install -r -f MG4Clima-1.5.4.apk
```

Poi apri il clima come al solito (tasto, barra o launcher): al primo avvio MG4 Clima si attiva da sola.

### Aggiornamenti

MG4 Clima **controlla da sola** se c'è una versione nuova: circa 2 minuti dopo l'accensione e poi ogni 6 ore. Se c'è,
all'apertura compare un avviso discreto con il pulsante **Aggiorna**. Si può controllare anche a mano da
**Impostazioni → Versione e aggiornamenti → Controlla**. Prima di installare, MG4 Clima controlla che il file sia quello
giusto (dimensione, impronta SHA-256 e firma). Si può aggiornare anche da computer, con lo stesso comando
dell'installazione.

Per problemi seri l'app può anche **aggiornarsi da sola** a una versione minima, solo ad auto ferma, e mostrare
**avvisi importanti** scritti nel repository (nella lingua dell'app, una volta sola o fino a quando premi OK).

### MG4 Store

C'è anche **MG4 Store**: scarica e aggiorna tutte le nostre app MG4 (launcher, Clima, Games e le prossime).
Si trova anche nel launcher MG4, con l'icona **Store**.
Repository: [github.com/ernestomicco2026-cell/store](https://github.com/ernestomicco2026-cell/store)

### Tornare al clima originale

- **Per un attimo**: Impostazioni → Strumenti → **App clima originale** (la sostituzione resta sospesa per 2 minuti).
- **Sempre**: Impostazioni → Apertura del clima → spegni **MG4 Clima al posto dell'app originale**.
- **Togliere MG4 Clima**, anche senza computer: Impostazioni → in fondo, pulsante rosso **Disinstalla**. Prima di togliersi MG4 Clima rimette tutto com'era. Da computer:
  `adb uninstall com.mg4.clima`.
  L'app clima originale torna subito quella di sempre.

### Comandi utili

```bash
# riavviare MG4 Clima senza spegnere l'auto
adb shell am force-stop com.mg4.clima

# vedere gli eventi di MG4 Clima (Ctrl+C per fermare)
adb logcat -s MG4Clima

# scaricare la diagnostica salvata da MG4 Clima
adb pull /sdcard/Android/data/com.mg4.clima/files/diagnostica.txt
```

### Segnalare un problema

In **Impostazioni → Strumenti → Diagnostica** ci sono lo stato letto dall'auto, il software riconosciuto, la versione
dell'app clima originale e gli ultimi eventi: uno screenshot di quella pagina basta per capire cosa succede.

I log diagnostici vengono inviati in forma anonima quando si esce dalla schermata, alla fine del test o della verifica e
con **Strumenti → Invia la diagnostica**: servono a capire come risponde ogni auto. Nessun dato personale: le impostazioni restano
nell'auto.

### Sostieni il progetto

MG4 Clima è e resterà **gratuito**. Se ti è utile e ti va di contribuire alle ore passate a svilupparlo e provarlo
in auto, puoi lasciare un'offerta: è del tutto **volontaria** e **non c'è un importo minimo**, puoi donare quello che
vuoi. Anche una stella al repository o una segnalazione di un problema sono un aiuto prezioso. Grazie!

Anche solo **2 €** sono un aiuto prezioso per continuare a sviluppare e provare in auto le nuove versioni.

[![Offrimi un caffè con PayPal](https://img.shields.io/badge/Offrimi%20un%20caff%C3%A8-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white)](https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT)

### Versioni

#### 1.5.4
- **Sbrinamento rapido:** con il clima spento si accendono sempre anche parabrezza e lunotto.
- **Controllo funzioni:** niente più segnalazioni di errore sul log giornaliero dopo mezzanotte, senza rete o con l'orologio non ancora aggiornato.

#### 1.5.3
- **Log giornaliero con l'orologio giusto.** All'accensione l'orologio dell'auto parte dal 01/01/2019 finché non riceve l'ora. Prima MG4 Clima salvava quella data, mandava un giornaliero troppo presto e poi un secondo «con le righe dal 2019-01-01», e il controllo dei log segnava un errore che non c'era. Adesso aspetta l'ora giusta: un solo giornaliero al giorno, niente più 2019 nei log.
- **Aggiornamenti più sicuri:** un aggiornamento senza il codice di controllo (sha256) non si scarica e non si installa. La regola Wi-Fi/dati non cambia.
- **Pulizia:** tolti testi che non servivano più, sistemata una traduzione tedesca.

#### 1.5.2
- **SWI69 e SWI132: tendina chiusa col comando giusto.** Aprendo MG4 Clima il pannello rapido della SystemUI si chiude col comando della SystemUI stessa (lo stesso del clima e del launcher originali). Prima MG4 Clima usava un comando che su queste auto non fa niente, e il log diceva lo stesso «chiuso». Il pannello grande del clima della SystemUI non si può chiudere dall'esterno: resta com'è e il log lo dice. SWI68 e SWI133 non cambiano.
- **Temperatura e ventola uguali:** due riquadri della stessa misura, con gli stessi tasti.

#### 1.5.1
- **Grafica rinnovata.** Colonna a tre riquadri: accensione grande e tonda in alto, temperatura un po' più piccola con le frecce su fondo tenue, ventola più grande. Tasti in basso divisi in gruppi (clima · ricircolo · aria · calore) con un solo stile «acceso»: pieno bianco (o scuro di giorno), arancio pieno per volante, sedili e sbrinamenti. A/C acceso non è più azzurro. Livello dei sedili in tre barrette grandi.
- **Volante riscaldato** colorato di arancio tenue, al posto del grande alone. Flusso dell'aria più visibile. Lo schermo del cruscotto non ripete più la temperatura esterna.
- **Tema all'avvio:** prima dello sblocco dell'auto MG4 Clima usa il tema salvato e lo rilegge appena può. Sparisce la riga «tema = fonte errore».
- **Log più puliti:** quando il sistema dell'auto si riavvia c'è una riga sola per avvio; gli errori di rete (aggiornamenti, invio dei log) una riga al giorno per tipo.

#### 1.5.0
- **Aggiornamenti: in Wi-Fi da soli, con la connessione dati solo col tuo ok.** In Wi-Fi gli aggiornamenti si scaricano come prima. Con la connessione dati dell'auto, che ha pochi MB, MG4 Clima chiede prima di scaricare e dice quanti MB servono («Più tardi» o «Scarica»), anche per gli aggiornamenti obbligatori. Se a metà la rete passa ai dati, lo scaricamento si ferma e riprende da dove era appena torna il Wi-Fi. Nuova voce Impostazioni › Versione e aggiornamenti › «Con la connessione dati: chiedi prima» (accesa di serie). Il controllo della versione, di pochi kB, si fa sempre.
- **Icona nuova**, uguale alle altre app MG4: riquadro scuro della stessa misura di MG4 Energia, ventola bianca al centro e riga arancione sotto.
- **Disinstalla in fondo alle impostazioni, in rosso.** Prima di togliersi MG4 Clima rimette tutto com'era: spegne lo sbrinamento rapido rimettendo il clima, toglie il pannello, sblocca la tendina e si toglie dai servizi di accessibilità. Se la disinstallazione non va a buon fine, MG4 Clima torna attiva come prima.

#### 1.4.10
- **Animazioni dell'aria di nuovo visibili sulla SWI69 e SWI132** (issue #20): con la direzione decisa dall'auto (AUTO, valore 7) si vede un flusso tenue verso il viso con la scritta «Direzione dell'aria automatica». Nel log ogni cambio di direzione è scritto con il valore dell'auto e cosa vuol dire.
- **Nuovo tasto Sbrinamento rapido** («Rapido», icona del parabrezza con MAX): accende insieme parabrezza, lunotto, ventola al massimo, aria sul parabrezza e A/C. Ripremendolo, o dopo 5 / 10 / 15 minuti (Impostazioni › Schermata, 10 di serie), rimette com'era quello che aveva cambiato.
- **Meno log: uno al giorno se va tutto bene.** Chiudendo l'app il log parte solo se c'è stato un errore o una novità; il resto arriva in un log «giornaliero» il giorno dopo. Senza rete, una sola riga al giorno.

#### 1.4.9
- **Comandi a destra o a sinistra** (issue #18): nuova voce Impostazioni › Schermata › «Lato dei comandi»: Segui la guida (di serie), Sinistra o Destra. Con Sinistra o Destra si spostano solo i comandi, il disegno del cruscotto resta com'è. Vale anche per il pannello sopra Android Auto e CarPlay.
- **Sedili con la guida a destra** (issue #12): con la guida a destra i comandi dei sedili guidatore e passeggero si invertono da soli. L'opzione ora è «Sedili: Automatico / Normali / Invertiti» (Automatico di serie; chi aveva acceso l'inversione a mano la ritrova come Invertiti). Il popup della 1.4.7 non c'è più.
- **Controlli automatici** nella diagnostica e nei log (righe `verifica.*`): lato dei comandi, sedili, tendina originale, Android Auto che si riprende lo schermo, tema del pannello sovrapposto.

#### 1.4.8
- **Frecce della temperatura colorate** (issue #17): la freccia per alzare è arancione (caldo), quella per abbassare è blu (freddo), come nel launcher. Si spengono in Impostazioni › Schermata › «Frecce della temperatura colorate» (accese di serie).
- **Bagliore al tocco** (issue #19): toccando temperatura, ventola e gli altri pulsanti, il pulsante si illumina e si spegne piano, come nella home del launcher. Col joystick il pulsante resta illuminato finché tieni premuto e si spegne piano quando lasci (prima c'era un contorno).

#### 1.4.7
- Invio dei log più sicuro (tramite server ponte).
- **Chiudendo MG4 Clima si torna all'app da cui l'hai aperta** (issue #16): launcher MG4 anche quando non è la home predefinita, app clima originale, Android Auto o CarPlay. Prima si finiva sulla home SAIC.
- **Guida a destra**: quando la attivi, MG4 Clima chiede una volta sola se invertire anche i comandi dei sedili (issue #12).
- Il log dice il vero sulla tendina originale (chiusa, lasciata o non chiusa); date dei log sempre con cifre normali.
- Diagnostica: righe nuove `log.invio`, `clima.chiusura` (al posto di `clima.ritorno`) e `clima.sedili`.

#### 1.4.6
- Con Android Auto il primo tocco sulla barra apre subito MG4 Clima; il tema scuro scelto nel launcher viene sempre seguito, più l'opzione Tema Automatico/Chiaro/Scuro; temperatura con frecce su/giù e ventola con sinistra/destra, come il joystick; opzione per invertire i sedili guida e passeggero (guida a destra); il pannello sovrapposto cambia tema anche aperto; verifica automatica corretta sulle auto con intervallo 17–33.

#### 1.4.5
- **Clima dalla barra in alto durante Android Auto e CarPlay (issue #9).** La zona sopra la barra si toglieva da sola dopo un secondo: il servizio scambiava la zona stessa, che è una finestra di MG4 Clima, per MG4 Clima aperta. Per lo stesso motivo la tendina clima originale veniva richiusa senza che comparisse niente. Ora "MG4 Clima aperta" vale solo con la schermata davvero visibile. Dopo il tocco MG4 Clima controlla entro 1 secondo di essere davanti; se Android Auto o CarPlay si riprendono lo schermo, si apre come pannello sopra la proiezione.
- **La tendina clima originale si chiude solo se MG4 Clima compare davvero**; altrimenti resta aperta.
- **Home originale dell'auto**: se MG4 Launcher viene tolto dal menu App di Android, MG4 Clima riaccende la home MG, così l'auto non resta su "Smartphone starting".
- Diagnostica: righe nuove `clima.aperta`, `clima.barra` (chi ha preso il tocco e cosa è successo dopo), `clima.pannello` e `clima.homeRescue`.

#### 1.4.4
- **La verifica rimette sempre tutto com'era.** Su una SWI68 la prova del sedile saltava un livello e lo lasciava acceso a 3. Ora dopo ogni pressione si aspetta che l'auto rilegga il livello (circa 2 secondi). Alla fine di ogni prova di sedili, volante e ricircolo il valore di partenza si rimette sempre: con il comando diretto (sedile spento, ricircolo interno o aria esterna), poi con le pressioni se serve, fino a 3 tentativi. Succede anche se la verifica si interrompe. Con l'auto in movimento niente pressioni.
- **Una prova fallita non si ripete a ogni verifica**: vale il risultato salvato, per versione di MG4 Clima e dell'app clima originale. Dopo una verifica fallita MG4 Clima non la ripropone da sola all'apertura; si può sempre rifare dalle impostazioni.
- **Clima dalla barra in alto durante Android Auto e CarPlay**: la zona sopra la barra ora si apre anche dove prima il sistema la rifiutava. Si prova prima una finestra della barra di stato, poi quella dell'accessibilità, poi una finestra di sistema.
- **Ritorno ad Android Auto e CarPlay**: se MG4 Clima è stata aperta con la proiezione davanti, alla chiusura torna lì e non alla home.
- **Chiudi da solo dopo**: opzione nuova (Mai, 10, 20, 30 o 60 secondi senza tocchi né tasti del joystick).
- **Tema giorno/notte dal sistema**: MG4 Clima legge il tema che il launcher scrive nel sistema. Se il valore manca o non cambia mai, valgono alba e tramonto come prima.
- Diagnostica: righe nuove `clima.ritorno` e, sulle SWI69/SWI132, `clima.tempGrezza` (il valore che l'auto riporta dopo ogni cambio di temperatura); nella verifica «ripristinato a … (comando diretto)» oppure «NON ripristinato».

<details>
<summary><b>Versioni precedenti</b></summary>

#### 1.4.3
- **Colori uguali al launcher MG4.** Di notte grigi neutri al posto delle tinte blu, anche nel cruscotto disegnato. I pulsanti accesi diventano pieni come nella home del launcher. Il blu resta solo per A/C e per l'aria fredda; il caldo ha lo stesso arancio di giorno e di notte.
- **Tema giorno/notte allineato al launcher.** Prima MG4 Clima seguiva solo il sistema, che su alcune auto resta fisso su "notte": il launcher era chiaro e il clima scuro. Ora usa la stessa regola del launcher: il sistema solo se è affidabile, altrimenti alba e tramonto. Quando il launcher pubblicherà il tema applicato, MG4 Clima userà direttamente quello.
- Diagnostica: riga nuova `tema` (fonte e tema applicato).

#### 1.4.2
- **Temperatura con l'intervallo vero dell'auto.** Sulle SWI68, SWI133 e DBI68 minimo e massimo si leggono dall'auto (17 = LO e 33 = HI restano solo come riserva). La verifica sale un grado alla volta fino a dove l'auto arriva davvero e usa quel valore come HI: sul modello turco DBI68, che si ferma a 31, la verifica ora passa.
- **SWI69 e SWI132:** la verifica prova LO tra 17, 16, 15,5 e 15 e HI tra 30,5, 31, 32 e 33, e tiene quelli che l'auto rilegge correttamente. Un LO che torna come HI viene scartato. Funzionano sia le auto con 15,5 = LO e 30,5 = HI sia quelle con 17 = LO e 33 = HI. Se l'auto si ferma prima (variante 16–28) o la ventola arriva solo a 8, lo si vede nella diagnostica.
- **Joystick:** l'esclusiva dei tasti si rimisura su ogni auto. Il filtro conta solo con la schermata aperta, anche quando l'app in primo piano viene letta in ritardo. All'apertura si controlla che il filtro sia davvero acceso nel sistema. Se i tasti non si possono tenere, i comandi dal joystick restano attivi e le impostazioni spiegano che volume e brano possono cambiare insieme al clima.
- **Altre app con il joystick** (es. MG4 Control): le impostazioni dicono quale app è e cosa fare.
- **Ventola come nell'originale:** "ventola −" alla velocità minima spegne il clima, "ventola +" a clima spento lo riaccende con il comando di accensione (anche dal joystick).
- **Pannello clima all'accensione dell'infotainment** (SWI68/SWI133): appena il servizio si collega, MG4 Clima controlla se il pannello è già sceso e lo richiude. Per 40 secondi lo richiude anche se scende dopo.
- **Clima durante Android Auto e CarPlay** (nuova opzione, spenta di default): con la proiezione davanti, un tocco al centro della barra in alto apre MG4 Clima.
- **Aggiornamenti da soli:** controllo circa 2 minuti dopo l'accensione e poi ogni 6 ore, con avviso discreto e pulsante Aggiorna. Con il campo "minima" in latest.json l'app si aggiorna da sola, solo ad auto ferma, con dimensione, SHA-256 e firma controllati e al massimo 3 tentativi. Avvisi importanti da releases/avvisi.json, nelle 8 lingue.
- Diagnostica: righe nuove `clima.intervallo`, `joystick.tasti del filtro`, `aggiornamento.stato`, `avvisi.stato`, `clima.proiezione`; la riga `joystick.esclusiva` dice anche se il flag è acceso nel servizio e quali altre app possono prendere i tasti.

#### 1.4.1
- **Joystick del volante solo per il clima**: con MG4 Clima aperta i tasti del joystick destro vengono presi prima che arrivino alla musica, quindi volume e brano non cambiano più mentre regoli il clima. È lo stesso metodo di MG4 Control, già provato in auto. Fuori da MG4 Clima i tasti passano tutti, come prima.
- Il filtro dei tasti resta pronto finché i comandi dal joystick sono accesi: anche il primo tasto dopo l'apertura resta al clima. Un tasto premuto con MG4 Clima aperta resta a MG4 Clima fino al rilascio, anche se intanto chiudi la schermata. In caso di errore il tasto passa sempre al sistema.
- Comandi dal joystick più rapidi: niente più attesa quando il tasto è preso dal filtro.
- Diagnostica: nella riga `joystick.esclusiva` si vede se c'è un'altra app che può prendere gli stessi tasti (es. MG4 Control).

#### 1.4.0
- **Icone nuove** per tutti i pulsanti, nello stile dei simboli dei tasti fisici dell'auto: ricircolo, aria esterna, ricircolo automatico, A/C, AUTO, ECO, sbrinamento parabrezza e lunotto, ventola, direzioni dell'aria, sedili e volante riscaldati, accensione.
- **Ricircolo chiaro a colpo d'occhio**: un'icona per ogni stato (interno, aria esterna, automatico) con la scritta dello stato sotto.
- **Stato attivo evidente**: icona più grande, colore acceso, sfondo evidenziato e bordo; i riscaldamenti in arancio; con l'auto spenta i pulsanti sono attenuati.
- Nuova opzione **Mostra le scritte sui pulsanti** (accesa di default): spenta, i pulsanti mostrano solo icone più grandi, come nella home del launcher.
- **Joystick del volante pronto subito**: associazione di fabbrica (su 297, giù 298, sinistra 299, destra 300, OK 301), senza passare da Prova tasti.
- **Joystick in esclusiva**: con MG4 Clima in primo piano si prova a tenere i tasti solo per il clima (filtro dei tasti dell'accessibilità), rilasciandoli appena si esce, anche in caso di crash o di un'altra app davanti. Il risultato va nella diagnostica (`joystick.esclusiva`). Se su un'auto non è possibile, i comandi dal joystick restano disponibili ma spenti di default, con la spiegazione nelle impostazioni.
- **Modalità clima del joystick dell'auto** (tasto ★ impostato su Clima): MG4 Clima la riconosce e non manda comandi doppi, mostra solo lo stato.
- **Joystick sinistro**: non è più una scelta (manda gli stessi tasti del destro). In Prova tasti si può controllare: se manda codici suoi si salvano, altrimenti compare "il joystick sinistro non è disponibile su questa auto".
- **Apertura più rapida** al posto dell'app clima originale: una schermata già pronta la copre subito mentre MG4 Clima si apre. Si può spegnere (Impostazioni → Apertura rapida). Nel log restano i tempi in "+N ms".
- **Software SWI131** riconosciuto come famiglia SWI69. Nella verifica, se LO o HI non tornano, si provano i valori possibili e si tiene quello che l'auto rilegge correttamente; se nessuno va, si nascondono solo LO o HI (temperatura dal minimo al massimo numerico) e la sostituzione resta possibile. Valori provati e scelti nel log.
- Popup **Novità** dopo l'aggiornamento, in tutte le lingue dell'app.
- Screenshot rifatti.

#### 1.3.3
- **Comandi dal joystick del volante** con MG4 Clima aperta: OK accende (in AUTO) o spegne, su/giù temperatura, sinistra/destra ventola; tenendo premuto il comando si ripete, e sulla schermata si illumina il tasto comandato. Si sceglie in Impostazioni → Apertura del clima (spento, joystick destro o sinistro). Fuori dalla schermata i tasti restano alle altre funzioni.
- Nuova schermata **Strumenti → Prova tasti del volante**: mostra il codice di ogni tasto e permette di associare il joystick.
- Test e verifica: il massimo della temperatura si raggiunge un grado alla volta, come col tasto +. Corregge la verifica che falliva solo su "32 / HI" con le app clima EH32_SOP.
- App clima originale 1.0.0_EH32_SOP_2407251338 (SWI68 R63) riconosciuta come verificata.
- Riconosciuto il software del mercato turco (DBI68), come SWI68.
- Se l'auto si muove durante il test o la verifica, compare un messaggio chiaro e si può riprendere da dove si era fermata.
- Chiusura con swipe: basta uno swipe più corto (60 px); i tocchi brevi non finiscono più nel log. Se il servizio di accessibilità non è attivo, un avviso spiega come attivarlo.
- Nel log l'ora in millisecondi ogni volta che compare l'app clima originale, anche quando non viene sostituita.

#### 1.3.1
- Chiusura con swipe più affidabile: nuova scelta **Automatico** (predefinita), swipe verticale sul pannello o dal bordo alto/basso dello schermo, tocco fuori dal pannello e tasto indietro. Ogni chiusura finisce nel log.
- Meno lampeggio con l'app clima originale: una sola sostituzione per apertura, al massimo una ogni 4 secondi, apertura senza animazione e con sfondo già scuro. Nel log i millisecondi tra la comparsa dell'originale e l'apertura di MG4 Clima.
- Pannello clima di sistema: l'interfaccia giusta si chiede al SystemUI dell'auto, non dipende più dal modello (corregge l'errore "Binder invocation to an incorrect interface" sulla SWI68 con software vecchio, es. R40).
- Riconosciuto il software SWI165 (stessa app clima della SWI68).
- Versioni dell'app clima originale HVAC.41131 e HVAC.47141 riconosciute come verificate.
- Test automatico: alla fine il ricircolo torna com'era.
- La richiesta di verifica compare anche quando l'auto non fornisce la velocità (SWI69); messaggio più chiaro per le versioni non verificate.
- SWI133: modello riconosciuto in automatico dal software; versione del clima originale più completa nei log.
- I valori che l'auto non fornisce non si mostrano più (es. impostazioni del clima automatico sulla SWI132).

#### 1.3.0
- Verifica dell'app clima originale: con una versione nuova MG4 Clima chiede di verificarla prima di sostituirla (Strumenti → Verifica app clima).
- Modalità officina (1, 3 o 7 giorni): l'app originale resta visibile per il tempo scelto.
- Chiusura con swipe, dal basso o dall'alto, scelta nelle impostazioni.
- Disinstallazione di MG4 Clima da Strumenti.
- Stile realistico sempre scuro; cambio giorno/notte aggiornato subito con l'app aperta.

#### 1.2.0
- **Due cruscotti da scegliere** (Impostazioni › Schermata › Cruscotto): **Disegnato**, nuovo e più fedele alla MG4, e
  **Realistico**, da una foto di una MG4 ripulita. Sugli schermi solo le indicazioni di MG4 Clima.
- **L'aria esce dalle bocchette vere** e passa **dietro al volante**. Il colore dice cosa sta facendo il clima e
  cambia gradualmente con la temperatura impostata: **blu** verso i 16°, **neutro** intorno ai 21°, **arancione** dai 26° in su.
- **Tema giorno e notte**, con i colori del launcher: chiaro di giorno, blu di notte.
- **Volante riscaldato**: la corona si accende con una linea arancione luminosa lungo il bordo.
- **AUTO**: con AUTO acceso, toccarlo cambia l'intensità **Bassa → Media → Alta**; i trattini sotto il tasto la mostrano
  e la ventola scrive "AUTO · Media". Si esce da AUTO toccando la ventola, come nell'app originale.
- **Impostazioni del clima originale** (SWI68, SWI133 e SWI69): intensità di AUTO, **segui la modalità di guida ECO**
  e **lunotto riscaldato automatico** (non sulla SWI69), lette e scritte nell'auto.
- **Tasti Parabrezza e Lunotto** nascosti di default (l'auto ha i tasti fisici): si attivano nelle impostazioni.
- **Multilingua come il launcher**: italiano, inglese, spagnolo, tedesco, portoghese, francese, turco e polacco. Segue la
  lingua dell'auto oppure si sceglie in Impostazioni › Schermata › Lingua.
- **Versione nelle impostazioni** (Versione e aggiornamenti), non più nella schermata.

#### 1.1.0
- **Pannello clima di sistema riconosciuto appena compare** (SWI68 e SWI133): MG4 Clima vede la finestra del pannello
  nel momento in cui si apre e la chiude subito con il comando del sistema.
- **Nuova scelta nelle impostazioni**: chiudere il pannello **sempre**, **solo con MG4 Clima aperto** oppure
  **lasciarlo**. Di default resta come prima (sempre).
- **Aria animata**: l'aria scorre dalle bocchette verso il viso, i piedi e ora anche il **parabrezza**; più veloce e fitta
  con la ventola alta, colore che passa gradualmente dal freddo al caldo con la temperatura. Si spegne nelle
  impostazioni (Schermata › Aria animata).

#### 1.0.2
- **Tasto per chiudere la schermata** in alto, accanto alle impostazioni.
- **Pannello clima di sistema chiuso più in fretta**: MG4 Clima riceve l'avviso di accensione del clima nello stesso
  istante del sistema (anche dal launcher o dal tasto fisico) e lo richiude subito, più volte nel primo secondo.
- Tolta dalle impostazioni la voce per installare l'integrazione col pannello clima: il sistema dell'auto non la
  accetta.

#### 1.0.1
- Integrazione col pannello clima di sistema: prima di scaricare controlla l'accesso e, se non riesce, dice il
  motivo esatto (connessione, accesso negato) e invia il log.

#### 1.0.0 — app unica (sperimentale)

- Un'unica app per SWI68, SWI69, SWI132 e SWI133: il modello si riconosce da solo (o si sceglie nelle impostazioni).

- Aggiornamenti dalle impostazioni, come MG4 Launcher.

- Integrazione facoltativa col pannello clima di sistema (SWI68 e SWI133): MG4 Clima ne prende il posto, anche dal

  tasto fisico del clima.

- Pannello clima di sistema richiuso subito anche quando si apre col tasto fisico.

- Impostazioni riscritte: Schermata, Apertura del clima, Pannello clima di sistema, Aggiornamenti, Auto, Strumenti.

#### SWI68 0.3.2-beta

- Comandi veri dalla schermata (verificati sull'auto con il test automatico).

- Bocchette come la MG4: laterale guidatore, due centrali, laterale passeggero.

- Impostazioni e conferme con la grafica del launcher.

- Test automatico: HI raggiunto un grado alla volta, AUTO come l'originale, direzione dell'aria rimessa com'era.

- Indicazione della direzione dell'aria automatica.

#### SWI68 0.2.0-beta

- Test automatico dei comandi e invio dei log.

- Registro dei cambi fatti dall'app originale o dai tasti fisici.

#### SWI68 0.1.0-beta — prima versione

- Schermata in sola lettura: stato reale del clima, tocchi che aprono l'app originale.

#### SWI69 / SWI132 0.1.0-beta — prima versione

- Stessa schermata, impostazioni e test automatico della SWI68, con il servizio clima di SWI69 e SWI132.

- Temperatura 16–30 °C con LO e HI; sedili e volante riscaldati nascosti.

#### SWI133 0.1.0-beta — prima versione

- Stessa schermata, comandi, impostazioni e test automatico della SWI68 (stesso servizio clima, codici verificati sul

  firmware della 133).

- Si apre dal launcher o dall'elenco app; il pannello clima originale resta disponibile dalle impostazioni.

</details>

<details>
<summary><b>Per sviluppatori: compilare, come comunica con l'auto, note</b></summary>

#### Compilare

Nessun Gradle: `MG4Clima/build.sh` usa aapt2, javac (bytecode 8), D8 e firma v1+v2 con la chiave platform AOSP
(la stessa del sistema dell'auto, build test-keys), necessaria per i permessi di sistema. L'APK esce in
`MG4Clima/build/`. La versione è in `MG4Clima/version.properties`.

**Testi e traduzioni:** stanno tutti in `MG4Clima/i18n.py` (una riga per testo, 8 lingue). Dopo una modifica:
`python3 i18n.py` rigenera `app/res/values*/strings.xml`, poi `./build.sh`.

Prima di compilare metti in `tools/` i file non inclusi nel repository: `android.jar` (API 28) e `d8.jar`.
`keys/platform.p12` è la chiave platform **pubblica** di test AOSP (password `android`). Non è inclusa nel repository: va messa in `keys/` prima di compilare.

```bash
cd MG4Clima && ./build.sh      # → build/MG4Clima-<versione>.apk
```

**Pubblicare una nuova versione:** aumenta `VERSION_CODE` e `VERSION_NAME`, compila, copia l'APK in `releases/`
(senza togliere i precedenti), aggiorna `releases/latest.json` (versione, file, dimensione, SHA-256, note) e le Versioni
qui sopra, poi commit e push. MG4 Clima controlla `releases/latest.json` e propone l'aggiornamento. Per la Release di
GitHub basta crearla con il tag `vX.Y.Z`: l'automazione `.github/workflows/allega-apk.yml` allega l'APK da sola.

#### Come comunica con l'auto

| Software | Servizio del clima | Note |
|---|---|---|
| SWI68, SWI133 | servizio veicolo SAIC (`com.saicmotor.service.vehicle` → `aircondition`) | temperatura 17–33, sedili e volante |
| SWI69, SWI132 | `com.saicmotor.caradapter` (`ICarHvacService`) | temperatura 16–30 (LO/HI), ventola 1–11 |

- Quale app è in primo piano, la sostituzione dell'app originale, la finestra pronta, lo swipe dal bordo e i tasti del
  joystick passano dal servizio di accessibilità di MG4 Clima, che non legge il contenuto dello schermo.
- I tasti del volante arrivano come tasti Android (joystick destro 297–301): il servizio li prende solo con la schermata
  in primo piano.

#### Note

- L'immagine del cruscotto realistico deriva da una foto di una MG4; marchi e immagini appartengono ai rispettivi proprietari.
- Le icone dei pulsanti seguono lo stile dei simboli ISO 2575; le lettere di A/C, AUTO ed ECO usano il carattere Inter (licenza OFL).

</details>

---

## English

Tesla-style climate screen for the **MG4** infotainment (EH32, Android Automotive 9), one app for **SWI68, SWI69,
SWI132 and SWI133**. It opens in place of the original climate app, which is **not modified**: if MG4 Clima is removed
or crashes, the original climate works as always. It controls the climate through the same car services and the same
commands as the original app: pressing an MG4 Clima button is like pressing the original one.

**Contents:** [Features](#features) · [Steering-wheel joystick](#steering-wheel-joystick) · [Verifying the original climate app](#verifying-the-original-climate-app) · [Installation](#installation) · [Updates](#updates) · [Going back to the original climate](#going-back-to-the-original-climate) · [Useful commands](#useful-commands) · [Reporting a problem](#reporting-a-problem) · [Support the project](#support-the-project) · [Changelog](#changelog)

### Features

- **Stylised MG4 dashboard** in the middle: steering wheel, instrument cluster, centre screen, console and the **four
  vents**. You can see **where the air goes** (face, feet, windscreen), with longer flows when the fan is faster,
  **orange** when heating and **blue** when cooling. **Drawn** or **realistic** dashboard (photo of an MG4), chosen in
  the settings.
- **On the driver's side**: power, temperature one degree at a time up to **LO** and **HI**, fan (OFF / 1…11 / A =
  automatic; from AUTO it restarts from the last speed; like the original, "fan −" at the lowest speed switches the
  climate off and "fan +" with the climate off switches it back on). With right-hand drive the screen is mirrored. The
  controls can also sit on the other side: Settings › Screen › "Controls side" (Follow driving side / Left / Right).
  With right-hand drive the driver and passenger seats are swapped automatically (Seats: Automatic / Normal / Swapped).
- **Buttons at the bottom**, with the **icons of the car's physical buttons** (ISO style): AUTO (with low / medium /
  high intensity), A/C, ECO, air to the windscreen / face / feet (combinable like the original), **recirculation** (one
  icon per state: inside, fresh air, automatic), windscreen and rear window demist (optional: the car already has the
  buttons), heated wheel and 3-level seats (only where present).
- **State at a glance**: an active button turns **solid**, like on the launcher home, with a larger icon; A/C on is
  **blue**, heating is **orange**; with the car off the buttons are dimmed.
- **Colours and theme like the MG4 launcher**: same palette, neutral greys at night. The day/night theme follows the
  launcher; where the system stays stuck on "night", MG4 Climate uses sunrise and sunset like the launcher.
- **Steering-wheel joystick**: with MG4 Clima open the right joystick controls only the climate (see below).
- **Quick opening**: when the original climate app opens, a ready screen covers it straight away while MG4 Clima opens.
  With MG4 Launcher the climate button opens MG4 Clima directly.
- **Climate during Android Auto and CarPlay** (option, off by default): with the projection in front, a tap in the middle
  of the top bar opens MG4 Clima (during projection the system doesn't open its own climate). Closing MG4 Climate takes
  you back to Android Auto or CarPlay if you opened it from there.
- **Close automatically after** (option, Never by default): MG4 Climate closes after 10, 20, 30 or 60 seconds without
  touches or joystick keys and goes back to where you opened it.
- **System climate panel** (SWI68 and SWI133): when the car opens it as the climate turns on or from the physical
  button, MG4 Clima closes it straight away (it can be left open).
- **Closing** with the ✕ button, a vertical swipe (also from the top or bottom edge of the screen), a tap outside the
  panel or the back button.
- **Automatic climate**: AUTO intensity and "follow ECO" of the original app, read and written in the car (where present).
- Full-page **settings** with the launcher's look: Screen (driving side, dashboard, animated air, labels on buttons,
  windscreen/rear window buttons, language), Automatic climate, Opening the climate (replacement, swipe, joystick, quick
  opening, system panel), Version and updates, Car and Tools (verification, test, steering-wheel key test, workshop
  mode, diagnostics).
- **Day and night theme** like the launcher, following the car.
- **Languages**: Italian, English, Spanish, German, Portuguese, French, Turkish and Polish, automatic like the car or
  chosen in the settings. After each update a **What's new** popup says what changed.

### Steering-wheel joystick

With **MG4 Clima open**, the **right joystick** on the steering wheel controls the climate:

| Key | What it does |
|---|---|
| **Up / Down** | temperature + / − (holding repeats) |
| **Left / Right** | fan − / + (holding repeats) |
| **OK** | turns the climate on in AUTO, or off |

The screen highlights the button being controlled. It is ready straight away: nothing to assign.

**The keys control only the climate** (from 1.4.1). MG4 Clima takes the key **before** the car sends it to the music,
through its accessibility service: volume and track don't change while you adjust the climate. It's the same method as
MG4 Control, tried in the car.

- Keys are taken **only with MG4 Clima in front**, and only the 5 of the right joystick. All other keys (phone, voice,
  ★, left keys and the ones below the screen) always work as before.
- As soon as you leave MG4 Clima, or another app comes to the front, the joystick goes straight back to the music.
- A key pressed with MG4 Clima open stays with MG4 Clima until it is released, even if you close it in the meantime.
- On any error the key goes to the system; if MG4 Clima crashes the block goes away with it.
- If on a car the keys can't be kept, MG4 Clima notices by itself after a few presses. The joystick controls stay on,
  but the settings say that on that software volume and track may change together with the climate.
- If the joystick is in the **car's climate mode** (★ key set to Climate in the vehicle settings), the car already
  controls the climate: MG4 Clima sends no double commands and only shows the state.
- **With another app using the joystick** (for example MG4 Control): the settings show which app it is and suggest
  turning the joystick off in the other app to use it with MG4 Clima.

It is turned on and off in **Settings → Opening the climate → Steering-wheel joystick**. **Tools → Test steering-wheel
keys** shows the key codes and lets you reassign the joystick. The left joystick sends the same keys as the right one:
it can be checked with **Try**.

### Verifying the original climate app

Every car has its own version of the original climate app (for example **HVAC.41131**). MG4 Clima replaces it only once
the version has been verified; otherwise it leaves the original and the climate works as before.

1. Stop the car, with the parking brake on, and switch the climate off.
2. Open MG4 Clima: the verification request appears. Or **Settings → Tools → Verify climate app**.
3. Confirm. The check takes about two minutes: it switches on and adjusts the climate, then restores everything.
4. If it succeeds, from then on MG4 Clima replaces the original app. If the car moves the check stops and can be resumed
   where it got to.

**LO** and **HI** are your car's own: on SWI68, SWI133 and DBI68 MG4 Clima reads them from the car, and the check
tests how far the car really goes (the Turkish DBI68 model, for example, stops at 31). On SWI69 and SWI132 the service
doesn't give them: the check tries the possible values and keeps the ones the car reads back correctly. If no value
works for LO or HI, only that one is hidden and replacement stays possible.

**Workshop mode** (Settings → Tools): suspends the replacement for 1, 3 or 7 days, so the workshop sees the original app.
When it expires everything comes back by itself.

### Installation

Download the APK from the [`releases/`](releases/) folder, then choose one of the two methods.

**Method 1 — From a USB stick (no computer).** You need to be able to open a file manager on the infotainment.

1. Copy `MG4Clima-1.5.4.apk` to a USB stick formatted as **FAT32** or **exFAT**.
2. Insert the stick, open the file manager and tap the APK.
3. If Android says it can't install apps from this source: tap **Settings**, enable **Allow from this source** and go back.
4. Tap **Install**.

**Method 2 — With adb from a computer.** You need a computer with [adb](https://developer.android.com/tools/releases/platform-tools)
connected to the car. The MG firmware may block normal app installation: the `-f` option allows it.

```bash
adb install -r -f MG4Clima-1.5.4.apk
```

Then open the climate as usual (button, bar or launcher): on first start MG4 Clima activates itself.

### Updates

MG4 Clima **checks for updates by itself**: about 2 minutes after switching on and then every 6 hours. If there is one,
a discreet notice with the **Update** button appears when you open it. You can also check by hand in
**Settings → Version and updates → Check**. Before installing, MG4 Clima checks that the file is the right one (size,
SHA-256 fingerprint and signature). You can also update from a computer, with the same command as the installation.

For serious problems the app can also **update itself** to a minimum version, only with the car stopped, and show
**important notices** written in the repository (in the app language, once or until you press OK).

### MG4 Store

There is also **MG4 Store**: it downloads and updates all our MG4 apps (launcher, Clima, Games and the next ones).
You can also find it in the MG4 launcher, with the **Store** icon.
Repository: [github.com/ernestomicco2026-cell/store](https://github.com/ernestomicco2026-cell/store)

### Going back to the original climate

- **For a moment**: Settings → Tools → **Original climate app** (the replacement stays suspended for 2 minutes).
- **Always**: Settings → Opening the climate → turn off **MG4 Climate instead of the original app**.
- **Removing MG4 Clima**, even without a computer: Settings → at the bottom, red **Uninstall** button. Before removing itself MG4 Climate puts everything back as it was. From a computer:
  `adb uninstall com.mg4.clima`. The original climate app comes back straight away.

### Useful commands

```bash
# restart MG4 Clima without switching the car off
adb shell am force-stop com.mg4.clima

# watch MG4 Clima's events (Ctrl+C to stop)
adb logcat -s MG4Clima

# download the diagnostics saved by MG4 Clima
adb pull /sdcard/Android/data/com.mg4.clima/files/diagnostica.txt
```

### Reporting a problem

**Settings → Tools → Diagnostics** shows the state read from the car, the detected software, the original climate app
version and the latest events: a screenshot of that page is enough to understand what is happening.

Diagnostic logs are sent anonymously when you leave the screen, at the end of the test or verification and with
**Tools → Send diagnostics**: they help understand how each car responds. No personal data: the settings stay in the car.

### Support the project

MG4 Clima is and will stay **free**. If you find it useful and would like to contribute to the hours spent developing it
and testing it in the car, you can leave a donation: it is completely **voluntary** and **there is no minimum amount**,
you can give whatever you like. A star on the repository or a bug report are a precious help too. Thank you!

Even just **€2** is a precious help to keep developing and testing new versions in the car.

[![Buy me a coffee with PayPal](https://img.shields.io/badge/Buy%20me%20a%20coffee-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white)](https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT)

### Changelog

#### 1.5.4
- **Quick defrost:** with the climate off, windscreen and rear window defrost now always switch on too.
- **Function check:** no more false daily-log errors after midnight, without network or before the clock is updated.

#### 1.5.3
- **Daily log with the right clock.** At start-up the car's clock begins at 01/01/2019 until it gets the time. Before, MG4 Climate saved that date, sent a daily log too early and then a second one "with the lines since 2019-01-01", and the log check showed an error that wasn't there. Now it waits for the right time: one daily log a day, no more 2019 in the logs.
- **Safer updates:** an update without its check code (sha256) is neither downloaded nor installed. The Wi-Fi/data rule does not change.
- **Clean-up:** removed texts no longer used, fixed a German translation.

#### 1.5.2
- **SWI69 and SWI132: shade closed with the right command.** When MG4 Climate opens, the SystemUI quick panel closes with the SystemUI's own command (the same one the original climate app and launcher use). Before, MG4 Climate used a command that does nothing on these cars, and the log still said "closed". The SystemUI's large climate panel cannot be closed from outside: it stays as it is and the log says so. SWI68 and SWI133 do not change.
- **Temperature and fan alike:** two cards of the same size, with the same buttons.

#### 1.5.1
- **Refreshed look.** Column of three cards: big round power button on top, slightly smaller temperature with arrows on a soft background, bigger fan. Bottom buttons in groups (climate · recirculation · air · heating) with one "on" style: solid white (or dark by day), solid orange for wheel, seats and defrosters. A/C on is no longer blue. Seat level in three big bars.
- **Heated wheel** tinted soft orange instead of the big glow. More visible airflow. The dashboard screen no longer repeats the outside temperature.
- **Theme at start-up:** before the car is unlocked MG4 Climate uses the saved theme and reads it again as soon as it can. The "theme = source error" line is gone.
- **Cleaner logs:** when the car's system restarts there is one line per start; network errors (updates, log sending) one line a day per type.

#### 1.5.0
- **Updates: by themselves on Wi-Fi, on mobile data only with your OK.** On Wi-Fi updates download as before. On the car's mobile data, which has few MB, MG4 Climate asks before downloading and says how many MB are needed ("Later" or "Download"), also for mandatory updates. If the network switches to mobile data halfway, the download pauses and resumes where it stopped as soon as Wi-Fi is back. New item Settings › Version and updates › "On mobile data: ask first" (on by default). The version check, a few kB, always runs.
- **New icon**, matching the other MG4 apps: dark square the same size as MG4 Energy, white fan in the middle and an orange line below.
- **Uninstall at the bottom of the settings, in red.** Before removing itself MG4 Climate puts everything back: it switches quick defrost off and restores the climate, removes the panel, unlocks the shade and removes itself from the accessibility services. If the uninstall does not go through, MG4 Climate is active again as before.

#### 1.4.10
- **Air animations visible again on the SWI69 and SWI132** (issue #20): when the car decides the direction (AUTO, value 7) a soft flow towards the face is shown with "Automatic air direction". Every direction change is logged with the car's value and its meaning.
- **New Quick defrost button** ("Quick", windscreen icon with MAX): turns on windscreen, rear window, fan at maximum, air to the windscreen and A/C together. Pressing it again, or after 5 / 10 / 15 minutes (Settings › Screen, 10 by default), puts back what it changed.
- **Fewer logs: one a day if all is well.** When the app closes a log is sent only after an error or something new; the rest arrives in one "daily" log the next day. Without network, a single line per day.

#### 1.4.9
- **Controls on the right or on the left** (issue #18): new item Settings › Screen › "Controls side": Follow driving side (default), Left or Right. With Left or Right only the controls move, the dashboard drawing stays as it is. It also applies to the panel over Android Auto and CarPlay.
- **Seats with right-hand drive** (issue #12): with right-hand drive the driver and passenger seat controls are swapped automatically. The option is now "Seats: Automatic / Normal / Swapped" (Automatic by default; if you had turned the swap on by hand you will find it as Swapped). The 1.4.7 popup is gone.
- **Automatic checks** in the diagnostics and in the logs (`verifica.*` lines): controls side, seats, original drop-down, Android Auto taking the screen back, theme of the overlay panel.

#### 1.4.8
- **Coloured temperature arrows** (issue #17): the arrow to raise is orange (warm), the arrow to lower is blue (cool), like in the launcher. You can turn them off in Settings › Screen › "Coloured temperature arrows" (on by default).
- **Glow on touch** (issue #19): touching temperature, fan and the other buttons makes the button light up and fade out slowly, like on the launcher home. With the joystick the button stays lit while you hold the key and fades out when you let go (before there was an outline).

#### 1.4.7
- Safer log upload (through a relay server).
- **Closing MG4 Climate goes back to the app you opened it from** (issue #16): the MG4 launcher even when it is not the default home, the original climate app, Android Auto or CarPlay. Before, you ended up on the SAIC home.
- **Right-hand drive**: when you turn it on, MG4 Climate asks once whether to swap the seat controls too (issue #12).
- The log tells the truth about the original drop-down (closed, left open or not closed); log dates always use plain digits.
- Diagnostics: new `log.invio`, `clima.chiusura` (replaces `clima.ritorno`) and `clima.sedili` lines.

#### 1.4.6
- With Android Auto the first touch on the bar opens MG4 Clima straight away; the dark theme chosen in the launcher is always followed, plus a Theme option Automatic/Light/Dark; temperature with up/down arrows and fan with left/right, like the joystick; option to swap driver and passenger seats (right-hand drive); the overlay panel changes theme while open; automatic check fixed on cars with a 17–33 range.

#### 1.4.5
- **Climate from the top bar during Android Auto and CarPlay (issue #9).** The zone over the bar removed itself after one second: the service took the zone, which is an MG4 Climate window, for MG4 Climate being open. For the same reason the original climate drop-down was closed while nothing appeared. Now "MG4 Climate open" holds only when the screen is really visible. After the tap MG4 Climate checks within 1 second that it is in front; if Android Auto or CarPlay take the screen back, it opens as a panel over the projection.
- **The original climate drop-down closes only if MG4 Climate really appears**; otherwise it stays open.
- **Car's original home screen**: if MG4 Launcher is removed from the Android Apps menu, MG4 Climate turns the MG home back on, so the car doesn't stay on "Smartphone starting".
- Diagnostics: new `clima.aperta`, `clima.barra` (who took the tap and what happened next), `clima.pannello` and `clima.homeRescue` lines.

#### 1.4.4
- **The check always puts everything back.** On an SWI68 the seat test skipped a level and left the seat on at 3. Now after each press it waits for the car to read the level back (about 2 seconds). At the end of every seat, steering wheel and recirculation test the starting value is always restored: with the direct command (seat off, recirculation or fresh air), then with presses if needed, up to 3 attempts. This happens even if the check stops. No presses while the car is moving.
- **A failed test is not repeated at every check**: the saved result is used, per version of MG4 Climate and of the original climate app. After a failed check MG4 Climate doesn't offer it again on its own when opened; it can always be run again from the settings.
- **Climate from the top bar during Android Auto and CarPlay**: the zone over the bar now opens where the system used to refuse it. A status bar window is tried first, then the accessibility one, then a system window.
- **Back to Android Auto and CarPlay**: if MG4 Climate was opened with the projection in front, closing it goes back there instead of the home screen.
- **Close automatically after**: new option (Never, 10, 20, 30 or 60 seconds without touches or joystick keys).
- **Day/night theme from the system**: MG4 Climate reads the theme the launcher writes to the system. If the value is missing or never changes, sunrise and sunset are used as before.
- Diagnostics: new `clima.ritorno` line and, on SWI69/SWI132, `clima.tempGrezza` (the value the car reports after each temperature change); in the check "ripristinato a … (comando diretto)" or "NON ripristinato".

<details>
<summary><b>Older versions</b></summary>

#### 1.4.3
- **Colours match the MG4 launcher.** Neutral greys at night instead of blue tints, in the drawn dashboard too. Active buttons turn solid like on the launcher home. Blue is kept only for A/C and cold air; heat has the same orange by day and by night.
- **Day/night theme aligned with the launcher.** MG4 Climate used to follow only the system, which on some cars stays stuck on "night": the launcher was light and the climate screen dark. It now uses the launcher's rule: the system only when it is reliable, otherwise sunrise and sunset. Once the launcher publishes its applied theme, MG4 Climate will use that directly.
- Diagnostics: new `tema` line (source and applied theme).

#### 1.4.2
- **Temperature with the car's real range.** On SWI68, SWI133 and DBI68 the minimum and maximum are read from the car (17 = LO and 33 = HI stay only as a fallback). The check goes up one degree at a time to where the car really goes and uses that value as HI: on the Turkish DBI68 model, which stops at 31, the check now passes.
- **SWI69 and SWI132:** the check tries LO among 17, 16, 15.5 and 15 and HI among 30.5, 31, 32 and 33, and keeps the ones the car reads back correctly. An LO that comes back as HI is discarded. Cars with 15.5 = LO and 30.5 = HI and cars with 17 = LO and 33 = HI both work. If the car stops earlier (16–28 variant) or the fan only goes up to 8, the diagnostics show it.
- **Joystick:** key exclusivity is measured again on every car. The filter counts only with the screen open, even when the foreground app is read late. When the screen opens it checks that the filter is really on in the system. If the keys can't be kept, the joystick controls stay on and the settings explain that volume and track may change together with the climate.
- **Other apps using the joystick** (e.g. MG4 Control): the settings say which app it is and what to do.
- **Fan like the original:** "fan −" at the lowest speed switches the climate off, "fan +" with the climate off switches it back on with the power command (from the joystick too).
- **Climate panel when the infotainment starts** (SWI68/SWI133): as soon as the service connects, MG4 Clima checks whether the panel has already dropped down and closes it. For 40 seconds it also closes it if it drops down later.
- **Climate during Android Auto and CarPlay** (new option, off by default): with the projection in front, a tap in the middle of the top bar opens MG4 Clima.
- **Updates by themselves:** a check about 2 minutes after switching on and then every 6 hours, with a discreet notice and the Update button. With the "minima" field in latest.json the app updates itself, only with the car stopped, with size, SHA-256 and signature checked and at most 3 attempts. Important notices from releases/avvisi.json, in the 8 languages.
- Diagnostics: new lines `clima.intervallo`, `joystick.tasti del filtro`, `aggiornamento.stato`, `avvisi.stato`, `clima.proiezione`; the `joystick.esclusiva` line also says whether the flag is on in the service and which other apps can take the keys.

#### 1.4.1
- **Steering-wheel joystick for the climate only**: with MG4 Climate open the right joystick keys are taken before they reach the music, so volume and track no longer change while you adjust the climate. It's the same method as MG4 Control, already tried in the car. Outside MG4 Climate all keys pass through, as before.
- The key filter stays ready while the joystick controls are on: even the first key after opening stays with the climate. A key pressed with MG4 Climate open stays with MG4 Climate until it is released, even if you close the screen in the meantime. On any error the key always goes back to the system.
- Faster joystick commands: no more waiting when the key is taken by the filter.
- Diagnostics: the `joystick.esclusiva` line shows whether another app can take the same keys (e.g. MG4 Control).

#### 1.4.0
- **New icons** for every button, in the style of the symbols on the car's physical buttons: recirculation, fresh air, automatic recirculation, A/C, AUTO, ECO, windscreen and rear window demist, fan, air directions, heated seats and wheel, power.
- **Recirculation clear at a glance**: one icon per state (inside, fresh air, automatic) with the state written below.
- **Obvious active state**: larger icon, bright colour, highlighted background and border; heating in orange; with the car off the buttons are dimmed.
- New option **Show labels on buttons** (on by default): when off, the buttons show only larger icons, like the launcher home.
- **Steering-wheel joystick ready straight away**: factory assignment (up 297, down 298, left 299, right 300, OK 301), no need to go through Test keys.
- **Exclusive joystick**: with MG4 Climate in the foreground it tries to keep the keys for the climate only (accessibility key filter), releasing them as soon as you leave, even after a crash or with another app in front. The result goes into the diagnostics (`joystick.esclusiva`). If it isn't possible on a car, the joystick controls stay available but off by default, with the explanation in the settings.
- **The car's joystick climate mode** (★ key set to Climate): MG4 Climate recognises it and doesn't send double commands, it only shows the state.
- **Left joystick**: no longer a choice (it sends the same keys as the right one). In Test keys it can be checked: if it sends its own codes they are saved, otherwise "the left joystick is not available on this car" appears.
- **Faster opening** in place of the original climate app: a ready screen covers it straight away while MG4 Climate opens. It can be turned off (Settings → Quick opening). The log keeps the "+N ms" timings.
- **SWI131 software** recognised as the SWI69 family. In the check, if LO or HI don't come back, the possible values are tried and the one the car reads back correctly is kept; if none works, only LO or HI are hidden (temperature from the numeric minimum to maximum) and replacement stays possible. Tried and chosen values in the log.
- **What's new** popup after updating, in every app language.
- New screenshots.

#### 1.3.3
- **Steering-wheel joystick controls** with MG4 Climate open: OK turns the climate on (in AUTO) or off, up/down temperature, left/right fan; holding repeats the command, and the screen highlights the button. Choose it in Settings → Opening the climate (off, right or left joystick). Outside the screen the keys keep their usual functions.
- New **Tools → Test steering-wheel keys** screen: shows the code of each key and lets you assign the joystick.
- Test and verification: the maximum temperature is reached one degree at a time, like with the + button. Fixes the verification that only failed on "32 / HI" with the EH32_SOP climate apps.
- Original climate app 1.0.0_EH32_SOP_2407251338 (SWI68 R63) recognised as verified.
- Turkish market software (DBI68) recognised, as SWI68.
- If the car moves during the test or verification, a clear message appears and it can be resumed where it stopped.
- Swipe to close: a shorter swipe is enough (60 px); short taps no longer go into the log. If the accessibility service isn't active, a notice explains how to enable it.
- The log shows the time in milliseconds every time the original climate app appears, even when it isn't replaced.

#### 1.3.1
- More reliable swipe to close: new **Automatic** option (default), vertical swipe on the panel or from the top/bottom edge of the screen, tap outside the panel and back key. Every close is logged.
- Less flicker with the original climate app: one replacement per opening, at most one every 4 seconds, opened without animation and with a dark background straight away. The log shows the milliseconds between the original appearing and MG4 Climate opening.
- System climate panel: the right interface is asked to the car's SystemUI and no longer depends on the model (fixes the "Binder invocation to an incorrect interface" error on SWI68 with old software, e.g. R40).
- SWI165 software recognised (same climate app as SWI68).
- Original climate app versions HVAC.41131 and HVAC.47141 recognised as verified.
- Automatic test: recirculation goes back to how it was at the end.
- The verification request also appears when the car doesn't provide the speed (SWI69); clearer message for unverified versions.
- SWI133: model detected automatically from the software; fuller original climate version in the logs.
- Values the car doesn't provide are no longer shown (e.g. automatic climate settings on SWI132).

#### 1.3.0
- Original climate app verification: with a new version, MG4 Climate asks to verify it before replacing it (Tools → Verify climate app).
- Workshop mode (1, 3 or 7 days): the original app stays visible for the chosen time.
- Swipe to close, from bottom or top, chosen in settings.
- Uninstall MG4 Climate from Tools.
- Realistic style always dark; day/night switch updates immediately while the app is open.

#### 1.2.0
- **Two dashboards to choose from** (Settings › Screen › Dashboard): **Drawn**, new and closer to the MG4, and
  **Realistic**, from a cleaned-up photo of an MG4. The screens only show MG4 Clima's information.
- **The air comes out of the real vents** and passes **behind the steering wheel**. The colour shows what the climate is
  doing and changes gradually with the set temperature: **blue** towards 16°, **neutral** around 21°, **orange** from 26° up.
- **Day and night themes**, with the launcher's colours: light by day, blue at night.
- **Heated steering wheel**: the rim lights up with a glowing orange line along its edge.
- **AUTO**: with AUTO on, tapping it changes the intensity **Low → Medium → High**; the dashes under the button show it
  and the fan reads "AUTO · Medium". Leave AUTO by touching the fan, as in the original app.
- **Original climate app settings** (SWI68, SWI133 and SWI69): AUTO intensity, **follow ECO drive mode** and **automatic
  rear window heating** (not on SWI69), read from and written to the car.
- **Windscreen and Rear window buttons** hidden by default (the car has physical buttons): they can be turned on in the
  settings.
- **Multilingual like the launcher**: Italian, English, Spanish, German, Portuguese, French, Turkish and Polish. It
  follows the car's language or can be chosen in Settings › Screen › Language.
- **Version in the settings** (Version and updates), no longer on the screen.

#### 1.1.0
- **System climate panel recognised as soon as it appears** (SWI68 and SWI133): MG4 Clima sees the panel window the
  moment it opens and closes it straight away with the system's own command.
- **New choice in the settings**: close the panel **always**, **only with MG4 Clima open** or **leave it**. By default
  it works as before (always).
- **Animated air**: the air flows out of the vents towards the face, the feet and now also the **windscreen**; faster
  and denser with a higher fan speed, colour fading gradually from cold to warm with the temperature. It can be turned
  off in the settings (Screen › Animated air).

#### 1.0.2
- **Button to close the screen** at the top, next to the settings.
- **System climate panel closed faster**: MG4 Clima gets the climate-on notice at the same moment as the system
  (also from the launcher or the physical button) and closes it straight away, several times in the first second.
- Removed from the settings the entry to install the system climate panel integration: the car's system doesn't
  accept it.

#### 1.0.1
- System climate panel integration: before downloading it checks access and, if it fails, tells the exact reason
  (connection, access denied) and sends the log.

#### 1.0.0 — one app (experimental)

- One app for SWI68, SWI69, SWI132 and SWI133: the model is detected by itself (or chosen in the settings).

- Updates from the settings, like MG4 Launcher.

- Optional integration with the system climate panel (SWI68 and SWI133): MG4 Clima takes its place, also from the

  physical climate button.

- System climate panel closed at once, also when opened with the physical button.

- Settings rewritten: Screen, Opening the climate, System climate panel, Updates, Car, Tools.

#### SWI68 0.3.2-beta

- Real commands from the screen (verified on the car with the automatic test).

- System pull-down menu blocked while MG4 Clima is open, closed at once from the physical button.

- Vents like the MG4: driver side, two central, passenger side.

- Settings and confirmations with the launcher's look.

- Automatic test: HI reached one degree at a time, AUTO like the original, air direction restored.

- Automatic air direction shown.

#### SWI68 0.2.0-beta

- Automatic command test and log sending.

- Log of the changes made from the original app or the physical buttons.

#### SWI68 0.1.0-beta — first version

- Read-only screen: real climate state, taps open the original app.

#### SWI69 / SWI132 0.1.0-beta — first version

- Same screen, settings and automatic test as SWI68, with the SWI69 and SWI132 climate service.

- Temperature 16–30 °C with LO and HI; heated seats and wheel hidden.

#### SWI133 0.1.0-beta — first version

- Same screen, commands, settings and automatic test as SWI68 (same climate service, codes checked on the 133 firmware).

- Opens from the launcher or the app list; the original climate panel is still available from the settings.

</details>

<details>
<summary><b>For developers: building, how it talks to the car, notes</b></summary>

#### Building

No Gradle: `MG4Clima/build.sh` uses aapt2, javac (bytecode 8), D8 and v1+v2 signing with the AOSP platform key (the same
as the car's system, test-keys build), required for the system permissions. The APK goes to `MG4Clima/build/`. The
version is in `MG4Clima/version.properties`.

**Texts and translations:** all in `MG4Clima/i18n.py` (one line per text, 8 languages). After a change:
`python3 i18n.py` regenerates `app/res/values*/strings.xml`, then `./build.sh`.

Before building put in `tools/` the files not included in the repository: `android.jar` (API 28) and `d8.jar`.
`keys/platform.p12` is the **public** AOSP test platform key (password `android`). It is not included in the repository: put it in `keys/` before building.

```bash
cd MG4Clima && ./build.sh      # → build/MG4Clima-<version>.apk
```

**Publishing a new version:** increase `VERSION_CODE` and `VERSION_NAME`, build, copy the APK into `releases/` (without
removing the previous ones), update `releases/latest.json` (version, file, size, SHA-256, notes) and the Changelog above,
then commit and push. MG4 Clima checks `releases/latest.json` and offers the update. For the GitHub Release just create
it with the `vX.Y.Z` tag: the `.github/workflows/allega-apk.yml` automation attaches the APK by itself.

#### How it talks to the car

| Software | Climate service | Notes |
|---|---|---|
| SWI68, SWI133 | SAIC vehicle service (`com.saicmotor.service.vehicle` → `aircondition`) | temperature 17–33, seats and wheel |
| SWI69, SWI132 | `com.saicmotor.caradapter` (`ICarHvacService`) | temperature 16–30 (LO/HI), fan 1–11 |

- The foreground app, replacing the original app, the ready screen, the edge swipe and the joystick keys go through
  MG4 Clima's accessibility service, which doesn't read the screen content.
- Steering-wheel keys arrive as Android keys (right joystick 297–301): the service takes them only with the screen in
  the foreground.

#### Notes

- The realistic dashboard image comes from a photo of an MG4; trademarks and images belong to their respective owners.
- The button icons follow the style of the ISO 2575 symbols; the letters of A/C, AUTO and ECO use the Inter typeface (OFL licence).

</details>
