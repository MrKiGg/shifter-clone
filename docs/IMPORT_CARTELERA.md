# Importar cartelera desde PDF

Menú ⋯ → «Importar cartelera desde PDF». Se elige el fichero con el
selector de documentos (`OpenDocument`, `application/pdf`, sin
permisos). Sustituye a la importación desde foto/OCR, que no leía
bien la captura pequeña (decisión de Jefe, 2026-12-21).

## Por qué PDF con texto exacto

El PDF oficial de Osakidetza trae capa de texto con posiciones
exactas, así que no hace falta OCR: se extrae con
**PdfBox-Android** (`com.tom-roush:pdfbox-android`, puerto
Apache-2.0 de Apache PDFBox, API 19+) en el propio móvil, sin red
y sin que el PDF salga del dispositivo. Al quitar ML Kit
desaparecen sus librerías nativas y los `abiFilters` solo-ARM: el
APK vuelve a servir también para emuladores x86.

Un PDF escaneado (solo imagen, sin capa de texto) no se puede leer
así: error claro en español («este PDF no trae texto…») y no se
pinta nada.

## Formato que se lee

La cartelera de Osakidetza: cabecera bilingüe con mes y año
(«Urtarrila / Enero 2027»), columnas de días 01..N y filas Plan
teórico / Plan real / Guardias / Ausencias / Presencias, con
leyenda de abreviaturas debajo (BT 07:30–14:30, D Descanso,
IG 14:30–21:30, M 08:00–15:00).

- **Solo se pinta la fila Plan real** (decisión de Jefe,
  2026-12-20), localizada por su etiqueta («Plan erreala» /
  «Plan real»).
- Mes en euskera o castellano (urtarrila/enero … abendua/diciembre).
- Códigos: `M` = Mañana, `IG` = Tarde (el turno que ya existe,
  aunque la leyenda lo describa como «Mañana»: manda su horario
  14:30–21:30), `BT` = turno BT (7:30–14:30, por defecto),
  `D` = descanso (Libre).
- Celda vacía o código desconocido: queda vacía y marcada dudosa
  (borde ámbar). Nunca se inventa un turno.
- PDF de varias páginas: se busca la página con Plan real; si hay
  varios meses, se importa el primero y la previa lo avisa.
- El parser sigue siendo tolerante (cabecera parcial, rejilla
  inferida desde el Plan real) por si el PDF cambia de maqueta,
  pero con texto exacto lo normal es leerlo todo sin dudosas.

## Vista previa y pintado

Antes de pintar se enseña el mes traducido a turnos de la app, con
el centro seleccionado. Tocar un día cicla
Mañana → Tarde → BT → Libre → vacío. Si falta algún turno, la
previa avisa y al confirmar se crea desde su plantilla por
defecto, con una excepción: si falta BT (por ejemplo porque se
borró) y la cartelera trae días BT, quedan en ámbar y la previa
obliga a elegir «Crear turno BT» o «Dejar BT vacío»; importar
nunca resucita un BT borrado en silencio.

Al confirmar se pinta ese mes en el centro seleccionado
sustituyendo lo que hubiera esos días (vacío = sin turno ese día),
con barra de deshacer (snapshot previo) y resincronización de
alarmas de turno y widgets. Cancelar no toca nada.

## Turno BT por defecto

`BT` 7:30–14:30 forma parte de `DEFAULT_SHIFTS`. En instalaciones
que ya existían se añade una sola vez (flag `bt_default_added` en
el DataStore, que no viaja en la copia de seguridad); si se borra
después, no resucita. En el cómputo horario BT ya contaba 7 h
(7,17 con solape) en `HourlyComputeCalculator.DEFAULT_HOUR_TABLE`.

## Código

- `data/CarteleraPdf.kt`: extracción PdfBox (palabras + cajas por
  página), detección de PDF sin texto y elección de mes.
- `data/CarteleraParser.kt`: lógica pura (elementos de texto →
  celdas), mapeo código→turno, ciclo de la previa y migración BT
  una vez.
- `ui/components/CarteleraImportSheet.kt`: hoja de origen y previa.
- Tests: `CarteleraPdfTest` (PDF sintético generado en el test con
  la geometría de enero 2027, dos meses y PDF sin texto),
  `CarteleraParserTest` (enero 2027 exacto, EU/ES, fallback
  geométrico, dudosas, BT una vez y BT borrado sin resucitar) y
  capturas Roborazzi de la previa con y sin turno BT.
