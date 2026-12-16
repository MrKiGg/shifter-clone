# Copia de seguridad de Txandaka

Formato del fichero que genera «Exportar copia» (menú ⋯ → Copia de
seguridad) y que acepta «Importar copia». Implementación en
`data/BackupLogic.kt` (sobre, validación y conteos) y
`ShiftRepository.snapshotBackupData` / `applyBackupData` (lectura y
escritura atómica en el DataStore `shifter_prefs`).

## Sobre, versión 1

```json
{
  "app": "txandaka",
  "version": 1,
  "exportedAt": "2026-12-16T15:30:00",
  "data": {
    "shifts": [ … ],
    "assignments_by_center": { "Basurto": { "2026-12-14": { … } } },
    "notes": { … },
    "user_profile": { … },
    "work_contracts": [ … ],
    "saved_patterns": [ … ],
    "selected_center": "Basurto",
    "center_names": ["Basurto", "Cruces", "Sin nombre", "Sin nombre", "Sin nombre"]
  }
}
```

- El fichero se llama `txandaka-backup-AAAA-MM-DD.json` y se comparte
  con el selector de Android (FileProvider, mismo camino que el .ics).
- Dentro de `data`, cada clave lleva su valor ya como JSON (objeto o
  lista), tal cual lo guarda el DataStore, salvo `selected_center`,
  que es texto. La copia es autocontenida: lo que nunca se ha guardado
  viaja con su valor por defecto (turnos de fábrica, centros por
  defecto, listas vacías).
- La clave legacy `assignments` **no viaja**. Si es lo único que hay
  (instalación antigua sin migrar), al exportar se convierte a
  `assignments_by_center` bajo «Basurto», igual que hace la migración
  interna. Al importar, la legacy se borra para que no resucite.

## Importación

1. Se elige el fichero con el selector del sistema (`OpenDocument`,
   sin permisos de almacenamiento).
2. **Validación completa antes de tocar nada**: sobre legible,
   `app` = `txandaka`, `version` soportada y cada clave parseable con
   las mismas exigencias que los parsers del repositorio, pero en
   estricto (esos parsers tragan errores y devuelven vacío; aquí un
   dato corrupto —un turno sin `id`, una categoría desconocida—
   rechaza la copia entera con un error en español y cero cambios).
3. **Vista previa** con conteos de lo que entra (turnos, días pintados
   por centro, notas, contratos, patrones y fecha de la copia) frente
   a lo actual. Cancelar no toca nada.
4. Al confirmar, primero se guarda lo actual como **copia previa**
   interna (`filesDir/backup-previo.json`, mismo formato) y después se
   escribe todo en una sola edición del DataStore. La hoja ofrece
   «Restaurar copia previa» para deshacer; al restaurarla, lo actual
   pasa a ser la nueva previa (se intercambian).
5. Tras importar se cancelan las alarmas de notas que ya no existen,
   se reprograman las de las notas nuevas, se resincronizan las
   alarmas de turno y se refrescan los widgets. La UI refleja los
   datos nuevos sin reiniciar, porque todo cuelga de los flujos del
   DataStore.

## Claves desconocidas o ausentes

- **Desconocidas** dentro de `data`: se ignoran. Así, una copia de una
  versión futura menor que añada claves sigue importando lo que esta
  app entiende (un salto de `version` mayor sí se rechaza con aviso).
- **Ausentes**: la importación es una sustitución completa, así que
  una clave que no viene en la copia se borra del DataStore y la app
  vuelve a su valor por defecto en esa clave (p. ej. sin
  `saved_patterns`, no quedan patrones). Las copias que genera la app
  siempre traen las ocho claves.
