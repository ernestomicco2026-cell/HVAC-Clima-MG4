// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright © 2026 ernestomicco2026-cell e gli autori dei contributi
package com.mg4.clima;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.5.0: prima di disinstallare MG4 Clima si rimette tutto com'era (regola comune delle app MG4):
 * <ul>
 *   <li>sbrinamento rapido acceso → spento, con il clima rimesso come prima;</li>
 *   <li>pannello sopra Android Auto/CarPlay tolto, tendina di sistema sbloccata (lo fa la schermata);</li>
 *   <li>chiave di sistema tolta: MG4 Clima esce dall'elenco dei servizi di accessibilità attivi (solo lei, gli altri
 *       restano); se era l'unico servizio, l'accessibilità torna spenta;</li>
 *   <li>app clima originale: MG4 Clima non la disattiva mai; se la trova disattivata la riattiva.</li>
 * </ul>
 * Poi manda il log ("disinstalla", al massimo 4 secondi di attesa) e solo dopo chiama la disinstallazione. Se la
 * disinstallazione non riesce, {@link #undo} rimette il servizio di accessibilità.
 */
final class Ripristino {
    private static final Handler main = new Handler(Looper.getMainLooper());

    private Ripristino() {
    }

    /** Dal thread principale. then parte quando il ripristino è finito e il log è inviato (o dopo 4 s). */
    static void prima(Context c, Runnable then) {
        Context app = c.getApplicationContext();
        List<String> fatti = new ArrayList<>(), ko = new ArrayList<>();
        long wait = 0;
        if (SbrinamentoRapido.active()) {
            SbrinamentoRapido.stop("disinstallazione");
            fatti.add("sbrinamento rapido spento e clima rimesso");
            wait = 3000;   // il ripristino del clima manda i comandi in sequenza
        }
        try {
            Pannello.hide("disinstallazione");
        } catch (Throwable ignored) {
        }
        fatti.add("pannello tolto");
        // app clima originale
        String pkg = ClimaGuard.hvacPkg(app);
        try {
            PackageManager pm = app.getPackageManager();
            pm.getApplicationInfo(pkg, 0);
            int st = pm.getApplicationEnabledSetting(pkg);
            if (st == PackageManager.COMPONENT_ENABLED_STATE_DISABLED || st == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
                    || st == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED) {
                pm.setApplicationEnabledSetting(pkg, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, 0);
                fatti.add("app originale " + pkg + " riattivata");
            } else fatti.add("app originale " + pkg + " già attiva");
        } catch (PackageManager.NameNotFoundException e) {
            fatti.add("app originale " + pkg + " non presente (pannello di sistema)");
        } catch (Throwable e) {
            ko.add("app originale " + pkg + " non controllata (" + e.getClass().getSimpleName() + ")");
        }
        // chiave di sistema: servizio di accessibilità
        String acc = removeAccessibility(app);
        if (acc.startsWith("tolta")) fatti.add("accessibilità " + acc);
        else ko.add("accessibilità " + acc);
        String after = check(app);
        if (after.contains("ANCORA")) ko.add(after);
        String v = (ko.isEmpty() ? Verifiche.OK + " " : Verifiche.KO + " " + TextUtils.join(", ", ko) + " · ")
                + TextUtils.join(", ", fatti) + " · controllo dopo: " + after;
        Verifiche.disinstalla = v;
        Store.event(app, "disinstallazione: ripristino · " + TextUtils.join(", ", fatti)
                + (ko.isEmpty() ? "" : " · non riuscito: " + TextUtils.join(", ", ko)));
        Store.event(app, "verifica.disinstalla: " + v);
        final boolean[] gone = {false};
        Runnable go = () -> {
            if (gone[0]) return;
            gone[0] = true;
            then.run();
        };
        main.postDelayed(() -> LogSend.send(app, "disinstalla", r -> main.post(go)), wait);
        main.postDelayed(go, wait + 4000);
    }

    /** Disinstallazione non riuscita o annullata: il servizio torna attivo. */
    static void undo(Context c) {
        ClimaGuard.ensureEnabled(c);
        Store.event(c, "disinstallazione non avvenuta: accessibilità rimessa (" + ClimaGuard.enabledState(c) + ")");
    }

    /** Toglie solo MG4 Clima dall'elenco dei servizi attivi. */
    private static String removeAccessibility(Context c) {
        try {
            String me = new ComponentName(c, ClimaGuard.class).flattenToString();
            String cur = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            List<String> keep = new ArrayList<>();
            boolean found = false;
            if (!TextUtils.isEmpty(cur)) for (String s : cur.split(":")) {
                if (s.isEmpty()) continue;
                if (s.equalsIgnoreCase(me) || s.equalsIgnoreCase(c.getPackageName() + "/.ClimaGuard")) found = true;
                else keep.add(s);
            }
            if (!found) return "tolta (non era nell'elenco)";
            Settings.Secure.putString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, TextUtils.join(":", keep));
            if (keep.isEmpty()) Settings.Secure.putInt(c.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 0);
            return "tolta" + (keep.isEmpty() ? " (era l'unico servizio: accessibilità spenta)" : " (" + keep.size() + " altri servizi lasciati attivi)");
        } catch (Throwable e) {
            return "non tolta (" + e.getClass().getSimpleName() + ")";
        }
    }

    /** Controllo vero dopo il ripristino: servizio non più nell'elenco. */
    private static String check(Context c) {
        return "non attiva".equals(ClimaGuard.enabledState(c)) ? "accessibilità non più attiva" : "accessibilità ANCORA attiva";
    }
}
