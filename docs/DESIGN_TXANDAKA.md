# Diseño Txandaka — opción B (índigo)

Sistema visual de la fase 1. La identidad sale del icono de la app:
índigo profundo y menta. Los tokens viven en
`ui/theme/Theme.kt` (`TxandakaColors`, `LocalTxandakaColors`).

## Tokens

| Token | Claro | Oscuro | Uso |
|---|---|---|---|
| Índigo | `#1B1464` | cabecera `#120E45` | Marca, cabecera, seleccionado |
| Menta | `#B8D4C8` | `#B8D4C8` | Subtítulo, contorno del mes en oscuro |
| Azul Osakidetza | `#282182` | `#282182` | Banda del mini calendario de cabecera (Pantone 273, RGB 40-33-130, manual oficial; solo el color, sin su logo) |
| Fondo | `#F6F7FB` | `#0D1021` | Fondo de pantalla |
| Superficie | `#FFFFFF` | `#171B33` | Celdas sin turno, barra inferior |
| Superficie variante | `#E8EAF6` | `#232B63` | Segmentado, chips neutros |
| Texto | `#1A1A2E` | `#E8EAF6` | Texto principal |
| Festivo | `#C62828` | `#EF9A9A` | Número del día festivo |
| Nota | `#F9A825` | `#F9A825` | Icono de nota (y punto si la nota no tiene texto) |
| Espiral metálica | `#565C6B`→`#E9ECF2`, ojal `#343947` | `#272C3B`→`#A7AFBF`, ojal `#04060E` | Anillas del borde superior de la hoja del mes |

Formas: celda 7dp en la vista Mes compacta (12dp en la imagen
compartida), tarjetas 16dp, pastillas 999dp. Separación de la
rejilla del mes: 2dp, con 5dp de margen lateral (compacto tipo
Shifter manteniendo índigo, decisión de Jefe el 2026-12-21 tras
comparar capturas: cabecera baja con título y subtítulo en una
columna, segmentado fino, rejilla casi a sangre, tinte de turno más
presente y barra inferior propia de ~54dp en vez de NavigationBar).
La imagen compartida mantiene el diseño anterior (14dp/4dp).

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
  Dentro, iconito de nota arriba a la izquierda y el texto a 8,5sp,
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
- Día fuera de mes: muestra su turno, nota, alarma y festivo
  atenuados (velo sobre el tinte), fuera del contorno, y se puede
  pintar y editar en el sitio sin saltar de mes (2026-12-21). El
  rango de Editar y el inicio de patrón también aceptan vecinos:
  el ViewModel trabaja por fecha, sin mirar el mes mostrado. La
  nota se muestra
  atenuada si la hay.
- Accesibilidad: cada celda anuncia fecha, hoy, festivo, turno(s),
  el texto de la nota y la alarma.

## Cabecera y navegación

Cabecera índigo con mini calendario (cuerpo blanco, banda Azul
Osakidetza `#282182`, anillas y puntitos menta; opción A elegida
por Jefe el 2026-12-26) junto a la marca TXANDAKA, selector de
centro en pastilla y
menú de desbordamiento (Perfil, Contratos, Estadísticas, Exportar,
Hoy). Título grande del mes/año/resumen con flechas y subtítulo con el
turno de hoy. Segmentado en pastilla Mes/Año/Resumen, paleta de pintar
con chips en tinte y seleccionado con anillo índigo y check, y barra
inferior Pintar/Editar/Patrón/Turnos con el activo en índigo.

## Fase 2 visual: hojas, editor y widgets

Toda la app habla el mismo lenguaje índigo/menta en claro y oscuro;
no quedan colores hardcodeados fuera de los tokens (salvo la ruleta
de matiz del selector de color personalizado y los colores que el
usuario elige para cada turno).

- **Hojas y diálogos** (`ui/components/TxandakaSurfaces.kt`): hojas
  inferiores con esquinas superiores de 24dp, superficie del tema y
  asa en `outlineVariant`; cabecera común con acento menta, título
  grande y subtítulo; tarjetas de 16dp con borde suave y pastillas
  para estados/centros. Diálogos de confirmación con esquinas de
  24dp y superficie del tema. Centros con cabecera índigo y
  seleccionado índigo/menta; gestor de turnos con cabecera índigo y
  filas en tarjeta con avatar en tinte del turno; patrones con
  celdas y chips en tinte y anillo índigo (menta en oscuro) al
  seleccionar; detalle de día con chips de turno en tinte, tarjeta
  de contrato en `primaryContainer` y alarma con selector de hora;
  exportar con calendarios en tarjeta y seleccionado destacado;
  perfil con tarjeta de complementos y stepper de trienios en
  pastilla.
- **Editor de turno**: vista previa en vivo con la celda real del
  calendario (`CalendarDayCell`: tinte, barra, abreviatura, anillo
  de hoy y alarma) junto a nombre, horario y alarma; selector de
  color en chips circulares con anillo y check al seleccionar
  (paleta completa en varias filas, sin recorte); horas de inicio,
  fin y alarma con `TimePicker` Material3 en diálogo (24 h, con
  opción de borrar en inicio/fin) en vez de campos de texto H/M.
  Mismos campos y misma lógica de guardado.
- **Estadísticas, resumen y año**: tarjetas redondeadas con acento
  superior y número grande; «por turno» en tarjetas con avatar en
  tinte y barra proporcional en el color derivado del turno
  (`shiftBarColor`); importes y balances positivos en menta
  (`positive`: menta oscura en claro, menta en oscuro), negativos
  en `error`. Año con mini-meses en tarjeta, celdas en tinte y hoy
  con anillo. Sin cambios de cálculo.
- **Contratos**: línea temporal ordenada por inicio, con punto y
  raíl índigo, contrato vigente destacado en `primaryContainer`
  con pastilla «Vigente», centro y turnicidad en pastillas y fechas
  en texto corto en español. Formulario en tarjeta.
- **Widgets Glance** (mes, semana y hoy): colores como
  `ColorProvider(day, night)` de Glance para seguir el tema del
  sistema; celdas en tinte de turno con
  abreviatura en `shiftOnTint` vía `ColorProvider(day, night)`,
  hoy en pastilla índigo (menta en oscuro), días vecinos
  atenuados, punto ámbar si hay nota y centro seleccionado en la
  cabecera. El widget de hoy lleva cabecera índigo, chip en tinte,
  nota del día y próximo turno de trabajo («Próximo: Mañana ·
  M 7:00»). Se mantiene el refresco por doble vía de la fase P0 y
  los datos por centro seleccionado.
- **Capturas**: `Phase2ScreenshotTest` graba editor, estadísticas,
  contratos y widget en claro y oscuro con datos deterministas. El
  widget es una réplica fiel en Compose (Glance se renderiza como
  RemoteViews en el launcher y no se puede capturar en JVM) con los
  mismos tokens y helpers; la captura de mes no cambia.

## Transición entre meses: parallax al arrastrar, paso de hoja con flechas

Híbrido elegido por Jefe el 2026-12-26 a partir de una referencia
de calendario de sobremesa con anillas: arrastrar desliza con
parallax (opción B del 2026-12-15) y las flechas pasan la hoja.
Solo en la vista Mes; Año y Resumen no cambian de gesto ni de
flechas (mueven el año como siempre).

- El arrastre horizontal sigue el dedo 1:1. El mes actual se
  desplaza con el dedo encogiendo hasta escala 0,96 y atenuándose
  hasta alfa 0,80 al completar.
- El mes entrante se renderiza de verdad detrás (turnos, notas,
  festivos y su propio contorno escalonado), desplazado solo el
  35% del ancho al empezar (parallax, no pegado al saliente), con
  escala 0,96→1 y alfa 0,60→1 hasta aterrizar.
- Al soltar: si el desplazamiento supera el 30% del ancho o hay
  un fling claro (≥1,1 anchos/segundo) en la dirección del
  arrastre, completa con muelle (spring, damping 0,88); un fling
  en contra devuelve el mes aunque se pasara el umbral. El estado
  del mes solo cambia al completar, sin salto al aterrizar.
- Las flechas ‹ › hacen paso de hoja: al ir al mes siguiente la
  hoja actual gira hacia arriba sobre su borde superior
  (rotationX con perspectiva, 620 ms ease-out sin rebote),
  mostrando el reverso en blanco con degradado, borde curvado
  sombreado, leve inclinación y sombra difusa sobre el mes
  entrante, que ya está montado debajo y se descubre de abajo
  arriba; el reverso invade por encima de la fila de pestañas y
  se desvanece al final. Al ir al anterior, la hoja del mes
  anterior baja desplegándose sobre el actual. El título cambia
  a mitad de giro,
  cuando la hoja va de canto. Los toques de flecha durante el
  giro se encolan (tope ±4) y se ejecutan en orden.
- Pintar no se rompe: el toque corto pinta como siempre y durante
  el arrastre/cierre se ignoran los toques de pintado hasta
  aterrizar. Con «reducir animaciones» del sistema (escala de
  animador a 0) el cambio es instantáneo.
- Rendimiento: solo `graphicsLayer` (translationX, escala, alfa);
  el progreso se lee dentro de la capa y no recompone las celdas.
  El mes entrante solo se compone durante el gesto o el cierre.
- Espiral metálica (pedida por Jefe el 2026-12-26, «para que
  parezca un calendario físico»): fila de anillas plateadas
  discretas sobre el borde superior de la hoja, solo en Mes —
  Año, Resumen y la imagen compartida no la llevan—. Alambre de
  12,5dp con degradado metálico y brillo desplazado, sombra
  suave, ojal oscuro en la hoja e inclinación mínima alterna;
  9–13 anillas según el ancho (12 en 412dp). Se reserva una
  franja de 15dp sobre la hoja para que sobresalgan sin tapar la
  fila de días de la semana. Quedan fijas como eje: la hoja gira
  bajo ellas en el flip y se desliza bajo ellas en el parallax.
  Decorativas, sin toques ni anuncio en lector de pantalla. En
  oscuro el metal va más apagado.
- Capturas deterministas en CI: mes en reposo, parallax a
  progreso fijo −0,45 y flip a 0,62 (reverso visible), en claro
  y oscuro, todas con la espiral (`month_light/dark.png`,
  `month_parallax_light/dark.png`, `month_flip_light/dark.png`).

## Compartir el mes como imagen

Menú ⋯ → «Compartir mes como imagen»: comparte el mes que se está
viendo y el centro seleccionado, pensado para WhatsApp.

- PNG de 1080px de ancho (360dp renderizados a densidad 3 con un
  GraphicsLayer de Compose, fuera de pantalla), vía FileProvider
  con `ACTION_SEND image/png`, como el .ics y la copia.
- Cabecera índigo con TXANDAKA, centro y mes en grande; la misma
  rejilla de la app (contorno escalonado, vecinos atenuados, hoy
  con anillo si es el mes actual, festivo en rojo, celda partida
  con dos turnos) y leyenda al pie solo con los turnos presentes
  ese mes, con su horario si lo tienen.
- Siempre en claro, aunque la app esté en oscuro: se lee mejor en
  chats y al imprimir.
- Sin el texto de las notas, que es personal: el día con nota solo
  lleva el punto ámbar y una línea al pie lo explica. Tampoco sale
  el icono de alarma ni el resaltado de contrato.
- Captura determinista en CI: `share_month.png` (diciembre de
  2026, hoy el 14, notas y doble turno); las capturas de mes en
  reposo no cambian.
