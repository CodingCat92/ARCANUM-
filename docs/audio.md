# ARCANUM 0.3.0 · Suoni e musica

In **Impostazioni → Suoni e musica** si può ascoltare il tema per 30 secondi, attivare il silenzio completo, scegliere la modalità notte e regolare cinque volumi. I valori iniziali sono 70% per il volume generale, 45% per la musica, 30% per l’ambiente, 65% per gli effetti e 30% per l’interfaccia. Le preferenze audio restano sul dispositivo, separate dal backup dell’agenda.

**Oggi, Agenda, Rituali e l’editor** si aprono in silenzio. Chi lo desidera può attivare la pioggia. Entrando in queste schermate si interrompono subito le tracce musicali e gli effetti di gioco. I promemoria seguono i canali di notifica di Android.

## Tracce locali

| Titolo | Schermate | File | Durata |
|---|---|---|---|
| Il primo lume | Storia e Regno | `tema.ogg` | 55,6 s |
| Le ampolle di mezzanotte | Laboratorio e profilo | `laboratorio.ogg` | 45 s |
| Il Custode d’ossidiana | Entrambe le ondate in arena | `battaglia.ogg` | 53 s |
| Pioggia | Ambiente facoltativo dell’agenda | `pioggia.ogg` | 24 s |

Le tracce e i nove effetti sono stati generati con Sound. Il montaggio ha regolato i livelli, accorciato le code silenziose e introdotto brevi dissolvenze. I 13 file in [res/raw](../app/src/main/res/raw) occupano 2.211.483 byte in Ogg Vorbis a 44,1 kHz. Musica e pioggia sono stereo, gli effetti mono.

## Comportamento e verifiche

`MediaPlayer` gestisce i brani e l’ambiente. Durante il passaggio fra brani possono suonare due tracce per una dissolvenza di 800 ms. La Sospensione Astrale attenua la musica in 200 ms e blocca gli effetti. `SoundPool` riserva due voci ai segnali tattici e quattro alle altre azioni. Gli avvisi di pericolo e la Frattura abbassano temporaneamente la musica. I segnali visivi restano disponibili anche in silenzio.

L’app interrompe l’audio quando passa in secondo piano. Una perdita temporanea del focus audio comporta una pausa o un’attenuazione. Dopo una perdita definitiva, un vecchio segnale di ripresa non può riavviare la riproduzione.

FFmpeg ha decodificato per intero tutti i file. Sette test di logica e quattro test Android con Robolectric, API 34, coprono i canali, il focus, la persistenza e dieci sequenze di cambi rapidi di schermata con riproduttori simulati. Restano da verificare all’ascolto su telefono la continuità dei loop, il volume percepito e la latenza dei segnali tattici.

Riferimento progettuale · Audio & Music Bible 1.1, pp. 84–94 del dossier consolidato.
