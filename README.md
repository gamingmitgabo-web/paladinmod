# Paladinmod

Fabric-Mod fuer Minecraft Java 26.4.1 (Java 25). Installiere Fabric Loader und Fabric API derselben Minecraft-Version und lege `paladinmod-1.0.0.jar` in den `mods`-Ordner.

## Rituale

Jedes Ritual wird durch Rechtsklick mit dem angegebenen Katalysator auf einen **Lodestone** im passenden Bereich ausgeloest. Die Zutaten muessen sich im Inventar befinden; das Ritual gibt einen kompletten Ruestungssatz und ein Schwert.

| Bereich | Katalysator | Zutaten |
| --- | --- | --- |
| Oberwelt | Emerald | 12 Diamanten, 16 Goldbarren, 1 Netherstern |
| Nether | Blaze Rod | 8 Netheritebarren, 16 Magmacreme, 16 Obsidian |
| Ende | Ender Eye | 8 Shulkerschalen, 8 Phantommembranen, 1 Drachenatem |

## Macht des Dracheneis

Wer ein Drachen-Ei im Inventar traegt, sammelt dauerhaft Spielzeit. Alle 10 Minuten steigt der Rang; die Effekte werden staerker und auf Rang 4/5 kommen Feuerresistenz und Regeneration hinzu. Der maximale Rang ist 5 (50 Minuten), um den Effekt im Mehrspielerserver begrenzt zu halten. Der Fortschritt wird am Spieler gespeichert und pausiert, solange das Ei nicht getragen wird.

## Bauen

Mit Java 25 aus dem Projektordner `./gradlew build` ausfuehren. Das Mod-JAR liegt unter `build/libs/`.