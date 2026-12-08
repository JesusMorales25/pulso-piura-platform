# Pulso Piura — contrato de experiencia

## Notificaciones

- `FloatingNotice` es el componente canónico para confirmar acciones breves o comunicar fallos de una operación ya finalizada.
- En móvil se ubica sobre la navegación inferior y en escritorio bajo la cabecera; permanece fuera del flujo para no mover formularios ni botones.
- Éxito usa lima, información usa turquesa y error usa coral; icono y texto acompañan siempre al color.
- Se anuncia mediante región viva, incluye cierre accesible y desaparece a los 4.5 segundos.
- Los errores que requieren corregir un campo o tomar una decisión permanecen también junto al control afectado; una notificación flotante no sustituye esa explicación.
- Los estados de carga ocupan el control o la región que está cargando y no se presentan como notificaciones.
- Los catálogos usan esqueletos con la geometría de sus tarjetas para evitar saltos entre la carga y el resultado.

## Navegación principal

- En móvil siempre hay cinco destinos en el mismo orden: Explorar, Actividad, Crear, Tercer tiempo y Perfil.
- Explorar regresa al inicio donde viven Encontrar partido y Reservar cancha; no crea un tercer modo de búsqueda.
- Crear abre el flujo de pichangas. Si la cuenta aún no activó el modo organizador, explica el requisito y lleva directamente a la activación en Perfil.
- Las herramientas administrativas aparecen en Perfil o en su consola y nunca reemplazan los cinco destinos principales.
- En la ficha móvil de un partido, el precio y la acción de unirse permanecen visibles sobre la navegación; para eventos pagados la acción se habilita tras aceptar la política.
- Durante el checkout móvil de cancha, el importe y la acción de pago permanecen visibles sobre la navegación y reflejan los mismos estados de aceptación, preparación y procesamiento que el formulario principal.
- La barra inferior distribuye sus cinco destinos en columnas iguales desde 320 px; ningún rol cambia su orden o geometría.

## Perfil e identidad

- La foto proviene de la identidad federada sincronizada por Keycloak y no se edita mediante una URL introducida por el usuario.
- Si Google no entrega una imagen o esta no carga, se presenta el icono neutro de usuario.
- Guardar el perfil actualiza la cabecera inmediatamente y confirma la operación con una notificación flotante.

## Sesión

- La sesión autenticada sobrevive recargas dentro de la pestaña mediante almacenamiento de sesión y nunca usa almacenamiento permanente del navegador.
- El token de acceso dura 5 minutos y se renueva automáticamente; una sesión activa admite hasta 8 horas de inactividad y 24 horas de duración máxima.
- Un vencimiento intenta renovar antes de cerrar la sesión. Solo un fallo definitivo elimina la identidad local y solicita ingresar nuevamente.

## Reserva y actividad

- La reserva directa muestra una única pantalla estable mientras valida la cancha y crea el bloqueo; el catálogo y el selector de horarios no aparecen durante esa preparación.
- Una retención activa aparece en Actividad para permitir completar el pago dentro de sus 5 minutos.
- Las retenciones vencidas o canceladas sin pago se conservan internamente para concurrencia y auditoría, pero no se muestran en el historial del jugador.
- Las reservas confirmadas, completadas y canceladas con algún pago permanecen visibles.

## Comprobantes y diálogos

- Desde un aviso, abrir una página enlazable con el comprobante exacto y su estado.
  La decisión y la corrección conservan botones identificables. Nunca se muestran
  datos para volver a transferir en esta ficha.
- El visor de la imagen usa FormSheet. Los diálogos comparten el icono de cierre,
  nombre accesible y área táctil de 44 px. En reservas, si el cambio de ancho
  oculta «Volver a la lista», devolver el foco a la reserva seleccionada.
- Las consultas periódicas de comprobantes se pausan con la pestaña oculta y
  se reanudan al volver. La autorización y los estados siguen siendo del servidor.

## Densidad en celular

- La barra superior no cubre los títulos de gestión. La portada deja espacio a
  la primera acción; los textos largos se ajustan al ancho sin truncarse.
- Los iconos acompañan etiquetas y valores, no añaden filas decorativas. Los
  controles de solo icono mantienen nombre accesible y área táctil de 44 px.
- El catálogo de partidos reúne los filtros secundarios en FormSheet con un
  contador de filtros y conserva visible el número de coincidencias. No cambia
  los criterios de búsqueda ni la lógica de reserva, pago o permisos.

### Perfil compacto

- La vista principal muestra identidad, accesos y estado de las capacidades, sin
  duplicar el correo como nombre. Editar datos, visitar las condiciones o
  solicitar una capacidad sucede en la hoja correspondiente con foco restaurado.
- Guardar correctamente cierra la edición y muestra el resultado. Si falla,
  el aviso permanece dentro del formulario y se conserva lo escrito.
- El acceso directo a `/perfil#capacidades` sigue funcionando desde Crear.

### Acciones y detalles en pantallas pequeñas

- Mantener el listado o resumen visible: «Crear partido» y «Crear complejo»
  abren el formulario en un toque, sin una pantalla intermedia.
- Mostrar fechas rápidas en el catálogo de canchas. Fecha exacta, deporte y
  zona se consultan en la misma hoja de filtros, sin empujar los resultados.
- Reservar las hojas para información secundaria y formularios. El precio, los
  horarios, los estados y las acciones de pago que requieran atención siguen a
  la vista en su contexto. El cierre devuelve el foco al botón de origen.
