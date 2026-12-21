# Importar cartelera desde foto

Menú ⋯ → «Importar cartelera desde foto». Se elige una foto de la
galería (photo picker, sin permisos) o se hace con la cámara
(`TakePicture` con `FileProvider` en caché, sin permiso `CAMERA`).

## Privacidad

El OCR es ML Kit **bundled** (`com.google.mlkit:text-recognition`):
el modelo viaja en el APK y la foto no sale del móvil ni necesita
red. El coste es tamaño de APK: con todas las arquitecturas pasaba
de 19,8 a 64,4 MB, así que el build lleva `abiFilters` solo ARM
(`arm64-v8a` + `armeabi-v7a`, decisión de Jefe 2026-12-21). El APK
deja de servir para emuladores x86/x86_64.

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
- Imagen pequeña (la captura de Jefe, 1280×223, celdas de ~30px):
  antes del OCR se amplía 2-3× con filtrado (lado mayor objetivo
  3600px, tope ~16 MP; en fotos grandes de cámara se limita el lado
  mayor y se aplica la orientación EXIF al bitmap). Aun así el
  parser es tolerante: la cabecera de días vale parcial (medio mes
  de días distintos en fila regular, sin exigir el día 1) y las
  columnas 1..N salen por regresión día→X, con confusiones de
  dígito inequívocas («O1», «l0», «2O»). Si ni así se lee la
  cabecera, la rejilla se infiere de la fila Plan real (etiqueta +
  ≥20 códigos equiespaciados, tolerando huecos); si faltan columnas
  en un extremo sin números que anclen el desplazamiento, toda la
  previa queda dudosa para revisar.
- Foto ligeramente inclinada: el parser estima la pendiente de la
  fila de días por regresión y normaliza las Y antes de agrupar
  filas (probado a ±1° y ±2° en tests JVM).

## Vista previa y pintado

Antes de pintar se enseña el mes traducido a turnos de la app, con
el centro seleccionado. Tocar un día cicla
Mañana → Tarde → BT → Libre → vacío. Si falta algún turno, la previa
avisa y al confirmar se crea desde su plantilla por defecto, con
una excepción: si falta BT (por ejemplo porque se borró) y la
cartelera trae días BT, quedan en ámbar y la previa obliga a elegir
«Crear turno BT» o «Dejar BT vacío»; importar nunca resucita un BT
borrado en silencio.

La URI de la foto de cámara se guarda en estado salvable
(`rememberSaveable`): girar el móvil tras «Hacer foto» ya no pierde
la foto, y si aun así volviera sin URI válida se avisa en español.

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
  geométrico, dudosas, inclinación ±1°/±2°, BT una vez y BT
  borrado sin resucitar, cabecera parcial con 18 días y sin día 1,
  confusiones O/1, rejilla inferida sin cabecera con y sin huecos,
  error sin cabecera ni fila convincente y escalado previo) y
  capturas Roborazzi de la previa con y sin turno BT.
