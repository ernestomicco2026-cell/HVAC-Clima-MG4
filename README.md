# MG4 Clima — HVAC

<!-- AVVISO-INIZIO (nota temporanea, da rimuovere entro il 2026-12-30) -->
> **Due parole da chi fa queste app** 🙂
>
> Queste app MG4 le faccio nel tempo libero, per passione e senza guadagnarci niente: non sono un programmatore di mestiere, e anzi ci metto anche dei soldi miei. In queste settimane ci ho messo tante ore, tolte al riposo e alle mie cose.
>
> Un chiarimento sul codice, perché voglio essere trasparente. Una parte legata all'avvio del launcher era partita dal progetto di Skittle (MG4Dash): l'avevo riadattata, ma veniva dal suo. Lavorando con l'AI mi sono fidato in buona fede e non me ne sono accorto. È stato un mio errore e mi sono scusato con lui. Skittle è stato corretto e disponibile: appena me l'ha fatto notare ho tolto e riscritto quella parte, e ho messo tutte le app sotto licenza GPL-3.0 con il suo credito, d'accordo con lui. Una cosa ci tengo a dirla: lui non mi ha mai attaccato. Le accuse sono arrivate da qualche utente, ed è soprattutto questo che mi ha amareggiato.
>
> Quel codice era nel launcher, dalle versioni di fine ottobre (SWI68 0.9.6, SWI69 0.3.9, SWI132 0.2.6, SWI133 0.2.6) fino alle ultime prima dell'aggiornamento della licenza (SWI68 1.4.5, SWI69 0.7.5, SWI132 0.6.5, SWI133 0.6.4). Nelle versioni attuali non c'è più: SWI68 2.0.0 e SWI69/SWI132/SWI133 1.0.0. Chi è aggiornato è a posto.
>
> Dietro queste app ci sono io e basta, non un'azienda. Quando sbaglio lo ammetto e correggo subito, come ho fatto stavolta. Vado avanti volentieri, perché ci tengo. Le app restano gratuite e libere (GPL-3.0), e nessuno è obbligato a usarle: chi le installa lo fa a proprio rischio. Grazie di cuore a chi capisce com'è nata questa cosa.
>
> ---
>
> **A word from the person behind these apps** 🙂
>
> I make these MG4 apps in my free time, out of passion and without earning anything from it: I'm not a professional developer, and I actually spend my own money on it. These past weeks I've put in a lot of hours, taken from my rest and my own things.
>
> A note about the code, because I want to be transparent. A part tied to the launcher's startup had come from Skittle's project (MG4Dash): I had reworked it, but it came from his. Working with AI I trusted it in good faith and didn't notice. It was my mistake, and I apologised to him. Skittle was fair and helpful: as soon as he pointed it out, I removed and rewrote that part, and I moved all the apps to the GPL-3.0 licence with credit to him, in agreement with him. One thing I want to make clear: he never attacked me. The accusations came from a few users, and that's mostly what upset me.
>
> That code was in the launcher, from the late-October versions (SWI68 0.9.6, SWI69 0.3.9, SWI132 0.2.6, SWI133 0.2.6) up to the last ones before the licence update (SWI68 1.4.5, SWI69 0.7.5, SWI132 0.6.5, SWI133 0.6.4). It's no longer in the current versions: SWI68 2.0.0 and SWI69/SWI132/SWI133 1.0.0. If you're updated, you're fine.
>
> Behind these apps there's just me, not a company. When I make a mistake I admit it and fix it right away, as I did this time. I'll keep going gladly, because I care about it. The apps stay free and open (GPL-3.0), and no one is required to use them: anyone who installs them does so at their own risk. Thank you to everyone who understands the spirit of this.
<!-- AVVISO-FINE -->

<p align="center"><img src="docs/hero.png" alt="MG4 Clima per l'infotainment MG4 SWI68, SWI69, SWI132 e SWI133, tema notte e giorno (simulazione) · MG4 Clima for the MG4 SWI68, SWI69, SWI132 and SWI133 infotainment, night and day theme (mock-up)" width="100%"></p>

<p align="center">
<b>Schermata del clima in stile Tesla per l'infotainment MG4: SWI68, SWI69, SWI132 e SWI133</b><br>
<i>Tesla-style climate screen for the MG4 infotainment: SWI68, SWI69, SWI132 and SWI133</i>
</p>

<p align="center">
<a href="releases/MG4Clima-2.0.2.apk"><img alt="Scarica / Download 2.0.2" src="https://img.shields.io/badge/Scarica%20%2F%20Download-2.0.2-2ea44f?style=for-the-badge&logo=android&logoColor=white"></a>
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
<td width="50%" valign="top"><img src="docs/giorno-scritte.png" alt="Tema giorno con le scritte" width="100%"><br>
<sub><b>Tema giorno con le scritte</b> · <i>Day theme with labels</i></sub></td>
<td width="50%" valign="top"><img src="docs/notte-icone.png" alt="Tema notte, solo icone" width="100%"><br>
<sub><b>Tema notte, solo icone</b> · <i>Night theme, icons only</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/realistico.png" alt="Cruscotto realistico, tema notte" width="100%"><br>
<sub><b>Cruscotto realistico, notte</b> · <i>Realistic dashboard, night</i></sub></td>
<td width="50%" valign="top"><img src="docs/raffresca.png" alt="Raffresca: aria azzurra" width="100%"><br>
<sub><b>Raffresca: aria azzurra</b> · <i>Cooling: blue air</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/realistico-giorno.png" alt="Cruscotto realistico, tema giorno" width="100%"><br>
<sub><b>Cruscotto realistico, giorno</b> · <i>Realistic dashboard, day</i></sub></td>
<td width="50%" valign="top"><img src="docs/novita-giorno.png" alt="Novità dopo un aggiornamento" width="100%"><br>
<sub><b>Novità dopo un aggiornamento</b> · <i>What's new after an update</i></sub></td>
</tr>
<tr>
<td width="50%" valign="top"><img src="docs/swi68-guida-destra.png" alt="Guida a destra" width="100%"><br>
<sub><b>Guida a destra</b> · <i>Right-hand drive</i></sub></td>
<td width="50%" valign="top"><img src="docs/sbrinamento-rapido-acceso-notte.png" alt="Sbrinamento rapido acceso" width="100%"><br>
<sub><b>Sbrinamento rapido acceso</b> · <i>Quick defrost on</i></sub></td>
</tr>
</table>

<sub>Simulazioni della grafica, valori di esempio · Design mock-ups, example values.</sub>

---

## Quale versione installare? / Which version should I install?

**Un solo APK per tutte le MG4**: il software dell'auto si riconosce da solo · **One APK for every MG4**: the car software is detected by itself.

| Software | Auto / Car | Temperatura / Temperature | Note / Notes |
|---|---|---|---|
| **SWI68 SAIC 1.0+** (SWI165, SWI167, DBI68) | MG4 | 17–33 | sedili e volante riscaldati · heated seats and wheel |
| **SWI69 Color Radio** (SWI131) | MG4 MY23 | 16–30 | |
| **SWI132** | MG4 MY24 | 16–30 | come la SWI69 · same as SWI69 |
| **SWI133** | MG4 Luxury MY24 | 17–33 | si apre dal launcher o dall'elenco app · opens from the launcher or the app list |

Il software della tua auto è scritto in **Impostazioni**, sotto il titolo · Your car software is shown in **Settings**, under the title.

---

## Video recensione / Video review

<a href="https://www.youtube.com/watch?v=AvaCQh5QNcQ"><img width="640" alt="Video recensione di MG4 Clima su YouTube · MG4 Clima video review on YouTube" src="https://img.youtube.com/vi/AvaCQh5QNcQ/hqdefault.jpg" /></a>

**[E il climatizzatore diventa in stile Tesla](https://www.youtube.com/watch?v=AvaCQh5QNcQ)**, la recensione di Ciro "Kankunen" Cunato su YouTube (in italiano). Grazie! ·
MG4 Clima review by Ciro "Kankunen" Cunato on YouTube (in Italian). Thank you!

---

## Italiano

Si apre al posto dell'app clima originale, che **non viene modificata**: se MG4 Clima viene tolta o va in crash, il clima
originale funziona come sempre. Usa gli stessi servizi e gli stessi comandi dell'app originale.

**Indice:** [Cosa fa](#cosa-fa) · [Joystick](#joystick-del-volante) · [Installazione](#installazione) · [Prima verifica](#prima-verifica) · [Aggiornamenti](#aggiornamenti) · [Tornare al clima originale](#tornare-al-clima-originale) · [Problemi](#segnalare-un-problema) · [Sostieni](#sostieni-il-progetto) · [Versioni](#versioni)

### Cosa fa

- **Cruscotto al centro**, disegnato o realistico, con il flusso dell'aria: arancione quando riscalda, azzurro quando raffresca.
- **Temperatura, ventola e accensione** dal lato del guidatore o dalla parte che scegli. Con la guida a destra la schermata si specchia e i sedili si invertono da soli.
- **Tutti i comandi**: AUTO con tre intensità, A/C, ECO, direzione dell'aria, ricircolo, parabrezza, lunotto, sedili e volante riscaldati (dove ci sono).
- **Sbrinamento rapido**: un tasto accende insieme quello che serve, poi rimette tutto com'era.
- **Android Auto e CarPlay** (opzione): un tocco al centro della barra in alto apre MG4 Clima, e chiudendola torni dov'eri.
- **Tema giorno/notte**, pulsanti con scritte o solo icone, chiusura automatica facoltativa.
- **8 lingue**: italiano, inglese, spagnolo, tedesco, portoghese, francese, turco e polacco.

### Joystick del volante

Con MG4 Clima aperta il joystick destro comanda solo il clima: volume e brano non cambiano.

| Tasto | Cosa fa |
|---|---|
| **Su / Giù** | temperatura + / − |
| **Sinistra / Destra** | ventola − / + |
| **OK** | accende il clima in AUTO, oppure lo spegne |

Chiusa MG4 Clima, il joystick torna alla musica. Se usi anche MG4 Control, spegni lì il
joystick. Su alcune auto i tasti non si possono riservare: in quel caso MG4 Clima lo scrive nelle impostazioni. Si regola
in **Impostazioni → Apertura del clima**.

### Installazione

**Da chiavetta USB**
1. Scarica l'APK con il pulsante in alto e copialo su una chiavetta **FAT32** o **exFAT**.
2. Nell'auto apri un file manager e tocca l'APK.
3. Se Android lo chiede, attiva **Consenti da questa fonte**, torna indietro e tocca **Installa**.

**Da computer, con [adb](https://developer.android.com/tools/releases/platform-tools)**

```bash
adb install -r -f MG4Clima-2.0.2.apk
```

Si può installare anche da [MG4 Store](https://github.com/ernestomicco2026-cell/Store).

### Prima verifica

MG4 Clima sostituisce l'app originale solo dopo aver verificato che su quell'auto funzioni tutto.

1. Ferma l'auto, con il **freno di stazionamento**, e spegni il clima.
2. Apri MG4 Clima e conferma la verifica, oppure **Impostazioni → Strumenti → Verifica app clima**.
3. Dura circa due minuti: prova i comandi e poi rimette tutto com'era. Se l'auto si muove, si ferma.

Finché la verifica non riesce resta l'app originale. Prima di portare l'auto in officina usa la **Modalità officina**
(Impostazioni → Strumenti): sospende la sostituzione per 1, 3 o 7 giorni. MG4 Clima segue anche la modalità officina
comune attivata da MG4 Store.

### Aggiornamenti

MG4 Clima controlla da sola se c'è una versione nuova. In Wi-Fi la scarica; con la connessione dati dell'auto prima chiede.
Prima di installare controlla dimensione, SHA-256 e firma. Per problemi seri può aggiornarsi da sola, solo ad auto ferma.

### Tornare al clima originale

- **Per 2 minuti**: Impostazioni → Strumenti → **App clima originale**.
- **Sempre**: Impostazioni → Apertura del clima → spegni **MG4 Clima al posto dell'app originale**.
- **Disinstallare**: Impostazioni → in fondo, pulsante rosso **Disinstalla**. Rimette tutto com'era. Da computer: `adb uninstall com.mg4.clima`.

### Segnalare un problema

Apri una [segnalazione](https://github.com/ernestomicco2026-cell/HVAC-Clima-MG4/issues) con uno screenshot di **Impostazioni → Strumenti → Diagnostica**.

MG4 Clima invia log diagnostici anonimi, senza dati personali: servono a capire come risponde ogni auto. Puoi mandarli
anche a mano con **Strumenti → Invia la diagnostica**.

### Sostieni il progetto

MG4 Clima è e resterà **gratuito**. Se ti è utile puoi lasciare un'offerta **volontaria**, senza importo minimo: anche
**2 €** sono un aiuto prezioso. Lo sono anche una stella al repository o una segnalazione. Grazie!

[![Offrimi un caffè con PayPal](https://img.shields.io/badge/Offrimi%20un%20caff%C3%A8-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white)](https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT)

### Versioni

#### 2.0.2
- **Tema:** giorno e notte seguono sempre MG4 Launcher, anche a schermata aperta; il cruscotto realistico ha anche la versione chiara.
- **Frecce della temperatura:** sempre colorate, arancione per alzare e blu per abbassare (tolta la voce nelle impostazioni).
- **Modalità officina:** segue anche quella comune di MG4 Store.
- **Novità:** finestra al centro dopo un aggiornamento.
- **Icone e correzioni:** nuove icone per aria esterna e ricircolo; disinstallazione che non si concludeva sulla SWI133; voce Licenza vuota nei controlli.

#### 2.0.1
- **Impostazioni:** voce Licenza con il testo completo della licenza; X dei pannelli piccola e tonda.
- **Schermata:** ingranaggio uguale alle altre app MG4.
- **Icona:** versione chiara con il tema giorno.

---

## English

It opens in place of the original climate app, which is **not modified**: if MG4 Clima is removed or crashes, the original
climate works as always. It uses the same car services and the same commands as the original app.

**Contents:** [Features](#features) · [Joystick](#steering-wheel-joystick) · [Installation](#installation) · [First check](#first-check) · [Updates](#updates) · [Going back](#going-back-to-the-original-climate) · [Problems](#reporting-a-problem) · [Support](#support-the-project) · [Changelog](#changelog)

### Features

- **Dashboard in the middle**, drawn or realistic, showing the airflow: orange when heating, blue when cooling.
- **Temperature, fan and power** on the driver's side or on the side you choose. With right-hand drive the screen is mirrored and the seats are swapped automatically.
- **All the controls**: AUTO with three levels, A/C, ECO, air direction, recirculation, windscreen, rear window, heated seats and wheel (where present).
- **Quick defrost**: one button turns on everything needed, then puts it all back as it was.
- **Android Auto and CarPlay** (option): a tap in the middle of the top bar opens MG4 Clima, and closing it takes you back.
- **Day/night theme**, buttons with labels or icons only, optional automatic closing.
- **8 languages**: Italian, English, Spanish, German, Portuguese, French, Turkish and Polish.

### Steering-wheel joystick

With MG4 Clima open the right joystick controls only the climate: volume and track do not change.

| Key | What it does |
|---|---|
| **Up / Down** | temperature + / − |
| **Left / Right** | fan − / + |
| **OK** | turns the climate on in AUTO, or off |

Once MG4 Clima is closed, the joystick goes back to the music. If you also use MG4 Control,
turn its joystick off. On some cars the keys cannot be reserved: in that case MG4 Clima says so in the settings. You
can change this in **Settings → Opening the climate**.

### Installation

**From a USB stick**
1. Download the APK with the button at the top and copy it to a **FAT32** or **exFAT** stick.
2. In the car, open a file manager and tap the APK.
3. If Android asks, enable **Allow from this source**, go back and tap **Install**.

**From a computer, with [adb](https://developer.android.com/tools/releases/platform-tools)**

```bash
adb install -r -f MG4Clima-2.0.2.apk
```

It can also be installed from [MG4 Store](https://github.com/ernestomicco2026-cell/Store).

### First check

MG4 Clima replaces the original app only after checking that everything works on that car.

1. Stop the car, with the **parking brake** on, and switch the climate off.
2. Open MG4 Clima and confirm the check, or use **Settings → Tools → Verify climate app**.
3. It takes about two minutes: it tries the controls, then puts everything back. If the car moves, it stops.

Until the check succeeds the original app stays. Before taking the car to a workshop use **Workshop mode**
(Settings → Tools): it suspends the replacement for 1, 3 or 7 days. MG4 Clima also follows the shared workshop mode
turned on from MG4 Store.

### Updates

MG4 Clima checks for new versions by itself. On Wi-Fi it downloads them; on the car's mobile data it asks first. Before
installing it checks size, SHA-256 and signature. For serious problems it can update itself, only with the car stopped.

### Going back to the original climate

- **For 2 minutes**: Settings → Tools → **Original climate app**.
- **Always**: Settings → Opening the climate → turn off **MG4 Climate instead of the original app**.
- **Uninstalling**: Settings → at the bottom, red **Uninstall** button. It puts everything back as it was. From a computer: `adb uninstall com.mg4.clima`.

### Reporting a problem

Open an [issue](https://github.com/ernestomicco2026-cell/HVAC-Clima-MG4/issues) with a screenshot of **Settings → Tools → Diagnostics**.

MG4 Clima sends anonymous diagnostic logs, with no personal data: they help understand how each car responds. You can also
send them by hand with **Tools → Send diagnostics**.

### Support the project

MG4 Clima is and will stay **free**. If you find it useful you can leave a **voluntary** donation, with no minimum amount:
even **€2** is a precious help. So are a star on the repository or a bug report. Thank you!

[![Buy me a coffee with PayPal](https://img.shields.io/badge/Buy%20me%20a%20coffee-PayPal-0070BA?style=for-the-badge&logo=paypal&logoColor=white)](https://paypal.me/ErnestoMicco?locale.x=it_IT&country.x=IT)

### Changelog

#### 2.0.2
- **Theme:** day and night always follow MG4 Launcher, even with the screen open; the realistic dashboard also has a light version.
- **Temperature arrows:** always in colour, orange to raise and blue to lower (settings item removed).
- **Workshop mode:** also follows the shared one from MG4 Store.
- **What's new:** centred window after an update.
- **Icons and fixes:** new icons for fresh air and recirculation; uninstall not completing on SWI133; empty License item in the checks.

#### 2.0.1
- **Settings:** License item with the full license text; small round X on panels.
- **Screen:** gear identical to the other MG4 apps.
- **Icon:** light version with the day theme.

---

## Note / Notes

- Per compilare: `cd MG4Clima && ./build.sh`, istruzioni in [`CLAUDE.md`](CLAUDE.md) · To build: `cd MG4Clima && ./build.sh`, instructions in [`CLAUDE.md`](CLAUDE.md) (in Italian).
- Il cruscotto realistico deriva da una foto di una MG4; marchi e immagini appartengono ai rispettivi proprietari · The realistic dashboard comes from a photo of an MG4; trademarks and images belong to their respective owners.
- Icone nello stile ISO 2575; lettere in carattere Inter (licenza OFL) · Icons in the ISO 2575 style; letters in the Inter typeface (OFL licence).

---

## Licenza / License

**IT:** MG4 Clima è software libero: il codice di questo repository è pubblicato con licenza [GNU GPL-3.0 o successive (GPL-3.0-or-later)](LICENSE). Puoi usarlo, studiarlo, modificarlo e ridistribuirlo, a condizione di mantenere la stessa licenza, i crediti e il codice sorgente pubblico. È fornito senza alcuna garanzia. Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi. Marchi, loghi, file e materiali di terzi (compresi quelli di MG e SAIC) restano dei rispettivi proprietari. Il carattere Inter resta con licenza OFL.

**EN:** MG4 Clima is free software: the code in this repository is released under the [GNU GPL-3.0 or later (GPL-3.0-or-later)](LICENSE) license. You may use, study, modify and redistribute it, provided you keep the same license, the credits and the source code public. It comes with no warranty. Copyright © 2026 ernestomicco2026-cell and the authors of the contributions. Third-party trademarks, logos, files and materials (including those of MG and SAIC) belong to their owners. The Inter typeface remains under the OFL license.
