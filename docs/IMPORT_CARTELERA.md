# Importar cartelera desde foto

Menú ⋯ → «Importar cartelera desde foto». Se elige una foto de la
galería (photo picker, sin permisos) o se hace con la cámara
(`TakePicture` con `FileProvider` en caché, sin permiso `CAMERA`).

## Privacidad

El OCR es ML Kit **bundled** (`com.google.mlkit:text-recognition`):
el modelo viaja en el APK y la foto no sale del móvil ni necesita
red. El coste es tamaño de APK (ver el PR de la fase).

## Formato que se lee

La cartelera de Osakidetza: cabecera bilingüe con mes y año
(«Urtarrila / Enero 2027»), columnas de días 01..N y filas Plan
teórico / Plan real / Guardias / Ausencias / Presencias.

- **Solo se pinta la fila Plan real** (decisión de Jefe, 2026-12-20).
  Se localiza por su etiqueta («Plan erreala» / «Plan real») y, si la
  etiqueta no se lee, geométricamente como la segunda fila de códigos
  bajo la cabecera de días.
- Mes en euskera o castellano (urtarrila/enero … abendua/diciembre).
- Códigos: `M` = Mañana, `IG` = Tarde (el turno que ya existe),
  `BT` = turno BT (7:30–14:30, por defecto), `D` = descanso (Libre).
- Celda vacía o código desconocido: queda vacía y marcada dudosa
  (borde ámbar). Nunca se inventa un turno.
- Si no se detectan mes/año, la fila de días o el Plan real, error
  claro en español y no se pinta nada.

## Vista previa y pintado

Antes de pintar se enseña el mes traducido a turnos de la app, con
el centro seleccionado. Tocar un día cicla
Mañana → Tarde → BT → Libre → vacío. Si falta algún turno, la previa
avisa y al confirmar se crea desde su plantilla por defecto.

Al confirmar se pinta ese mes en el centro seleccionado sustituyendo
lo que hubiera esos días (vacío = sin turno ese día), con barra de
deshacer (snapshot previo) y resincronización de alarmas de turno y
widgets. Cancelar no toca nada.

## Turno BT por defecto

`BT` 7:30–14:30 forma parte de `DEFAULT_SHIFTS`. En instalaciones
que ya existían se añade una sola vez (flag `bt_default_added` en el
DataStore, que no viaja en la copia de seguridad); si se borra
después, no resucita. En el cómputo horario BT ya contaba 7 h
(7,17 con solape) en `HourlyComputeCalculator.DEFAULT_HOUR_TABLE`.

## Código

- `data/CarteleraParser.kt`: lógica pura (elementos OCR → celdas),
  mapeo código→turno, ciclo de la previa y migración BT una vez.
- `data/CarteleraOcr.kt`: adaptador ML Kit (elementos + cajas).
- `ui/components/CarteleraImportSheet.kt`: hoja de origen y previa.
- Tests: `CarteleraParserTest` (enero 2027 exacto, EU/ES, fallback
  geométrico, dudosas, BT una vez) y captura Roborazzi de la previa.
