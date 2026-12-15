# Diseño Txandaka — opción B (índigo)

Sistema visual de la fase 1. La identidad sale del icono de la app:
índigo profundo y menta. Los tokens viven en
`ui/theme/Theme.kt` (`TxandakaColors`, `LocalTxandakaColors`).

## Tokens

| Token | Claro | Oscuro | Uso |
|---|---|---|---|
| Índigo | `#1B1464` | cabecera `#120E45` | Marca, cabecera, seleccionado |
| Menta | `#B8D4C8` | `#B8D4C8` | Subtítulo, contorno del mes en oscuro |
| Fondo | `#F6F7FB` | `#0D1021` | Fondo de pantalla |
| Superficie | `#FFFFFF` | `#171B33` | Celdas sin turno, barra inferior |
| Superficie variante | `#E8EAF6` | `#232B63` | Segmentado, chips neutros |
| Texto | `#1A1A2E` | `#E8EAF6` | Texto principal |
| Festivo | `#C62828` | `#EF9A9A` | Número del día festivo |
| Nota | `#F9A825` | `#F9A825` | Icono de nota (y punto si la nota no tiene texto) |

Formas: celda 12dp, tarjetas 16dp, pastillas 999dp. Separación de la
rejilla del mes: 4dp, con 14dp de margen lateral.

## Regla del contorno del mes

Requisito de admin: **el mes actual se resalta como bloque**. Un
contorno de 3dp sigue la forma escalonada real del mes (la primera y
la última semana suelen ser parciales) y los días de los meses vecinos
quedan fuera del contorno y atenuados. En claro el contorno es índigo;
en oscuro, menta, porque el índigo se perdería sobre el fondo.

Hoy se marca aparte —anillo y número en pastilla— para no confundirlo
con el contorno del mes.

## Anatomía de la celda

- Fondo: tinte suave del color del turno (`shiftTint`), nunca el color
  saturado a pantalla completa.
- Barra lateral de 4dp con el color del turno (`shiftBarColor`).
- Abreviatura abajo a la izquierda, en el color del turno oscurecido
  en claro y aclarado en oscuro (`shiftOnTint`) para que se lea sobre
  el tinte.
- Número del día arriba a la derecha; en rojo si es festivo según el
  centro seleccionado (`HolidayCalendar`).
- Nota (estilo Shifter, pedido por Jefe el 2026-12-15): capa que
  ocupa casi toda la celda (inset 3dp, esquinas 9dp) con fondo de
  superficie semitransparente (~55% en claro, ~58% en oscuro), de
  modo que el tinte y la barra de color del turno se perciben debajo.
  Dentro, iconito de nota arriba a la izquierda y el texto a 9sp sin partir palabras,
  hasta 4 líneas con elipsis, con hueco arriba para iconos/número y
  abajo para la abreviatura. Número, abreviatura(s) y alarma se
  dibujan sobre la capa y siguen leyéndose; el punto ámbar solo
  queda para notas sin texto. Fuera de mes la capa va atenuada.
- Alarma: icono pequeño arriba a la izquierda (a la derecha del de
  nota si hay nota).
- Dos turnos: celda partida en horizontal, una mitad por turno; la
  capa de nota va sobre la celda partida sin romperla y ambas
  abreviaturas se redibujan sobre la capa.
- Rango seleccionado en modo Editar: velo índigo sobre la celda, más
  fuerte en los extremos.
- Día fuera de mes: fondo atenuado, sin turno; la nota se muestra
  atenuada si la hay.
- Accesibilidad: cada celda anuncia fecha, hoy, festivo, turno(s),
  el texto de la nota y la alarma.

## Cabecera y navegación

Cabecera índigo con marca TXANDAKA, selector de centro en pastilla y
menú de desbordamiento (Perfil, Contratos, Estadísticas, Exportar,
Hoy). Título grande del mes/año/resumen con flechas y subtítulo con el
turno de hoy. Segmentado en pastilla Mes/Año/Resumen, paleta de pintar
con chips en tinte y seleccionado con anillo índigo y check, y barra
inferior Pintar/Editar/Patrón/Turnos con el activo en índigo.
