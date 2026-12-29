# Qonecta+ · Manual de usuario

**Idiomas:** **Español** · [Português](MANUAL.pt.md) · [English](MANUAL.en.md) · [Italiano](MANUAL.it.md) · [Deutsch](MANUAL.de.md)

Manual para conductores de la versión **0.3** de Qonecta+, de **[CharlysEV](https://github.com/CharlysEV)**, a partir de [HeadQLink](https://github.com/ryazrm/headqlink), de **ryazrm**
([CharlysEV/qonecta](https://github.com/CharlysEV/qonecta)).
Qonecta+ es el nuevo nombre de HeadQLink desde la versión 0.2.52 (la misma app; se instala encima y conserva los ajustes).
Los nombres de botones y menús aparecen «entre comillas», tal como los muestra la app en español.

> [!WARNING]
> Haz toda la configuración **con el coche aparcado**. No toques el móvil mientras conduces, y no veas vídeos, TV,
> páginas web ni juegos en la pantalla del coche si no está parado.

**Resumen rápido**

1. Instala el APK desde [GitHub Releases](https://github.com/CharlysEV/qonecta/releases).
2. Abre Qonecta+ y sigue el asistente de 3 pasos hasta que la «Comprobación» diga «Todo listo».
3. En el coche: activa la zona Wi-Fi del móvil, abre la app de espejo en la pantalla del coche y pulsa «Conectar».
4. Cuando aparezca Android Auto, bloquea el móvil y guárdalo.

## Índice

1. [Qué es y qué necesitas](#1-qué-es-y-qué-necesitas)
2. [Instalación](#2-instalación)
3. [Primer arranque](#3-primer-arranque)
4. [Uso en el coche](#4-uso-en-el-coche)
5. [Ajustes útiles](#5-ajustes-útiles)
6. [Calor y batería](#6-calor-y-batería)
- [Preguntas frecuentes](#preguntas-frecuentes)
7. [Solución de problemas](#7-solución-de-problemas)
8. [Exportar el log para pedir ayuda](#8-exportar-el-log-para-pedir-ayuda)
9. [Seguridad, privacidad y aviso legal](#9-seguridad-privacidad-y-aviso-legal)

---

## 1. Qué es y qué necesitas

Qonecta+ lleva **Android Auto** a la pantalla del **Leapmotor C10** usando la conexión de espejo que el coche ya trae
(la de su app QDLink/SSPLink). No hace falta ningún adaptador ni cable: el móvil y el coche se hablan por Wi-Fi, y el
móvil puede ir **bloqueado y con la pantalla apagada**. No necesita root.

Puedes elegir entre dos modos:

| Modo | Qué ves en el coche |
|---|---|
| «Auto» (recomendado) | Android Auto a pantalla completa: mapas, música y mensajes. Es el más ligero para el móvil y el enlace. |
| «Auto extendido» | Lo mismo, con un panel propio a la izquierda con más información del coche y del viaje (ruta, conducción, viajes, instrumentos, eficiencia) y más funciones (fotos, vídeos, web, TV, radio, juegos). |

**Qué necesitas**

| | |
|---|---|
| Coche | Leapmotor C10 con su app de espejo (proyección del móvil) en la pantalla. También funciona en un **T03** con Android Auto normal (comprobado por un usuario). |
| Móvil | Android con **Android Auto** instalado. Se recomienda **Android 10 o superior**; elegir el idioma de la app necesita Android 13. |
| Probado en | Samsung Galaxy **S25 Ultra** con **Android 16** y Android Auto 17.7 y 17.9. Otros móviles pueden funcionar, pero no se han probado. |
| Android Auto 17.4 o superior | Hace falta activar una vez su **modo desarrollador** y el servicio de **accesibilidad** de Qonecta+. La app te guía (sección 3). Con versiones anteriores no hace falta. |
| Internet (opcional) | Solo para funciones de «Auto extendido» como rutas, tiempo o radio. |

> [!NOTE]
> **Estado de las pruebas.** Qonecta+ es un proyecto personal y experimental. En un viaje real con un C10, un
> S25 Ultra y la conexión «Punto de acceso del móvil», Android Auto funcionó en dos sesiones de unos 16 minutos cada
> una. En esa prueba el móvil se calentó demasiado, así que esta versión añade el perfil de imagen «Coche», el apagado
> de la pantalla del móvil y la adaptación al calor (sección 6). La conexión Wi-Fi Direct con el motor QDAuto todavía
> no se ha probado en el coche.

---

## 2. Instalación

Qonecta+ no está en Google Play: se instala con un archivo APK.

### Instalar

1. En el móvil, abre [github.com/CharlysEV/qonecta/releases](https://github.com/CharlysEV/qonecta/releases).
2. En la versión más reciente, despliega **Assets** y toca el archivo `.apk` (algo como `com.headqlink.app_0.2….apk`).
3. Abre el archivo descargado (desde la notificación o desde Mis archivos › Descargas).
4. Android te dirá que no puede instalar apps desconocidas de esa fuente. Toca **Ajustes**, activa **Permitir de esta
   fuente** y vuelve atrás.
5. Toca **Instalar**.

<!-- captura: aviso de Android «instalar apps desconocidas» -->

> [!TIP]
> **Aviso de Play Protect.** Como la app no viene de Google Play, Play Protect puede avisar de que es una app
> desconocida o bloquearla. Si confías en este proyecto, toca **Más detalles › Instalar de todas formas**.
>
> **Samsung:** si está activado el **Bloqueador automático** (Ajustes › Seguridad y privacidad), no te dejará instalar
> APK. Desactívalo para instalar y vuelve a activarlo después si quieres.

### Actualizar

1. Descarga el APK nuevo de la misma página de Releases.
2. Instálalo encima del que tienes: se conservan tus ajustes.
3. Abre Qonecta+ y mira la «Comprobación»: **Android suele desactivar la accesibilidad al actualizar** y hay que
   volver a activarla. Desde la 0.2.62, si pasa, Qonecta+ te lo dice con una notificación que abre el ajuste.

> [!IMPORTANT]
> Solo se puede actualizar con un APK **firmado con la misma clave**, es decir, de las Releases de este fork. Si Android
> dice que la app no se ha instalado o que entra en conflicto con otra, es que tienes una versión con otra firma (por
> ejemplo, el HeadQLink original de ryazrm, que usa el mismo identificador, o una que compilaste tú). Desinstálala
> primero; perderás sus ajustes.

### Desinstalar

1. Si no vas a volver a usarla: en los ajustes de Android Auto puedes salir del modo desarrollador (menú ⋮).
2. Ajustes de Android › Aplicaciones › Qonecta+ › **Desinstalar**.
3. Los logs exportados se quedan en Descargas/Qonecta+: bórralos a mano si no los quieres.

---

## 3. Primer arranque

La primera vez que abres Qonecta+ aparece un asistente de 3 pasos. Hazlo con el coche aparcado; mejor aún, dentro del
coche y con la app de espejo abierta en su pantalla.

### Paso 1 de 3: bienvenida

Pantalla «Tu móvil, en la pantalla del C10», con lo que hace falta «Antes de empezar». Pulsa «Empezar».

### Paso 2 de 3: modo y conexión

<!-- captura: paso 2 del asistente, modo y conexión -->

**«¿Qué quieres ver en el coche?»** Elige «Auto extendido» o «Auto» (tabla de la sección 1).

> [!NOTE]
> **Privacidad en «Auto extendido».** Sus paneles usan la ubicación del móvil, si le das permiso, y servicios abiertos
> de internet: OpenStreetMap y OSRM para la ruta y los cargadores, Open-Meteo para el tiempo y el viento, y
> radio-browser.info para la radio. Para calcularlo, a esos servicios les llega tu posición o tu destino. Si no lo
> quieres, elige «Auto» o no concedas el permiso «Fotos, vídeos, música y ubicación».

**«Conexión con el coche»**

| Opción | Cómo funciona | Recomendación |
|---|---|---|
| «Punto de acceso del móvil» | El coche se conecta a la zona Wi-Fi de tu móvil. | **Recomendada con «Auto»**: es la que se ha probado en el C10, también con la pantalla apagada. |
| «Wi-Fi Direct» | El coche crea la red y el móvil se une. La zona Wi-Fi del móvil tiene que estar apagada. | Es la conexión del HeadQLink original. Con el motor QDAuto aún no se ha probado en el coche. |
| «Cable USB» | El móvil va por cable al puerto USB de datos del coche, sin Wi-Fi. | **Recomendada con «Auto extendido»**: imagen a 60 fps y sin cortes de radio, y el móvil carga. Solo funciona si el coche pone el móvil en modo accesorio, como hace el C10. Ver [Conexión por cable USB](#conexión-por-cable-usb). |

> [!TIP]
> La etiqueta «Recomendado» cambia con el modo: «Punto de acceso del móvil» con «Auto» y «Cable USB» con «Auto
> extendido». Elige la que quieras antes de pulsar «Continuar».

Pulsa «Continuar». Podrás cambiar el modo y la conexión cuando quieras con el botón «Cambiar» de la pantalla principal.

### Paso 3 de 3: «Preparar Auto extendido» (o «Preparar Auto»)

Aquí está la **Comprobación**: una lista con todo lo que necesita tu configuración. Es la misma que verás después en el
menú ⚙ › «Comprobación».

<!-- captura: pantalla Comprobación -->

**Cómo leerla**

- Arriba pone «Todo listo» (verde) o «Faltan N cosas»: en rojo si falta algo obligatorio y en ámbar si solo falta algo
  recomendado.
- Cada fila lleva un icono (✓ hecho, ! falta, ✕ error, ? no se sabe, … comprobando, i consejo), su importancia
  («Obligatorio», «Recomendado», «Opcional» o «Consejo») y un **botón que te lleva al ajuste exacto**.
- Se actualiza sola al volver a Qonecta+.

**Fila por fila.** Solo salen las que importan para tu modo y tu conexión.

| Fila | Qué significa | Qué pulsar |
|---|---|---|
| «Android Auto» | Tiene que estar instalado y activado. Muestra su versión. | «Instalar» (Play Store) o «Info. de la app» si está desactivado. |
| «Accesibilidad de Qonecta+» (Obligatorio con Android Auto 17.4 o superior; Opcional con el arranque manual) | Qonecta+ la usa para arrancar Android Auto sin que lo veas y para recibir los toques del coche. En Ajustes de Android se llama **«Qonecta+ táctil»**. | «Activar» y enciende «Qonecta+ táctil». Ver el aviso de debajo. |
| «¿Sin accesibilidad?» (Consejo, solo si falta la accesibilidad) | Puedes arrancar tú el servidor de Android Auto y no activarla. | «Arranque manual» (ver [Sin accesibilidad](#sin-accesibilidad-arranque-manual-del-servidor-de-android-auto)). |
| «Modo desarrollador de Android Auto» (Obligatorio con 17.4 o superior) | Android Auto solo acepta una «pantalla de coche» dentro del móvil a través de su modo para desarrolladores. Se activa una vez. | «Abrir AA» y sigue la guía de debajo. «Comprobar» lo verifica (necesita la accesibilidad activada). |
| «Servidor de Android Auto» (Información, solo con el arranque manual) | Lo que se sabe **sin conectarse a él** (una conexión de prueba lo bloquearía): «En uso por Qonecta+», «No atiende» (los intentos con el coche fallan) o, si no se sabe, cómo arrancarlo. Nunca impide conectar: si no atiende, Qonecta+ te avisa y lo reintenta. | «Abrir AA» (⋮ › «Parar servidor» si aparece y ⋮ › «Iniciar servidor de la unidad principal») o «Modo automático». |
| «Notificaciones» (Recomendado) | Para ver el estado de la conexión y los avisos. | «Permitir» (o «Abrir» si las bloqueaste). |
| «Batería sin restricciones» (Recomendado) | Para que Android no cierre Qonecta+ con la pantalla apagada ni bloquee la conexión automática. | «Permitir» y acepta el aviso de Android. |
| «Samsung: apps que nunca se suspenden» (Consejo, solo Samsung) | Samsung cierra apps en segundo plano por su cuenta. No se puede comprobar desde la app. | «Abrir» y elige «Sin restricciones». Además: Ajustes › Batería › Límites de uso en segundo plano › Aplicaciones que nunca se suspenden › añade Qonecta+. |
| «Gestor de energía de …» (Consejo, otras marcas) | Xiaomi, Honor, Oppo y otras tienen su propio ahorro de batería. | «Abrir» y permite el inicio automático o la actividad en segundo plano. |
| «Zona Wi-Fi del móvil» (Obligatorio con «Punto de acceso del móvil») | La zona Wi-Fi tiene que estar encendida. Si está bien, dice «Zona Wi-Fi activa (…)». | «Abrir» y actívala. |
| «Banda de 5 GHz» (Consejo) | La app no puede leerlo. En 5 GHz va mejor, porque en 2,4 GHz la radio se comparte con el Bluetooth del coche. | «Abrir»: elige 5 GHz y desactiva el apagado automático de la zona Wi-Fi. |
| «Dispositivos Wi-Fi cercanos» o «Ubicación» (Obligatorio con «Wi-Fi Direct») | Permiso para unirse a la red Wi-Fi Direct del coche («Ubicación» en Android 12 o anterior). | «Permitir» (o «Abrir» si lo denegaste). |
| «Wi-Fi activado» (Obligatorio con «Wi-Fi Direct») | Wi-Fi Direct necesita el Wi-Fi encendido, aunque no estés conectado a ninguna red. | «Abrir». |
| «Zona Wi-Fi apagada» (Obligatorio con «Wi-Fi Direct») | Wi-Fi Direct no funciona con la zona Wi-Fi encendida. | «Abrir» y apágala. |
| «QDLink» (Recomendado) | La app oficial QDLink está instalada en el móvil. Si está abierta, ocupa el puerto 18463 y el coche no encuentra a Qonecta+. | «Info. de la app» › «Forzar detención» antes de conectar. |
| «QDLink» o «Puerto 18463» en rojo («Ocupado») | QDLink (u otra app) está abierta ahora mismo. | «Forzar detención». |
| «Bluetooth (dispositivos cercanos)» (Obligatorio si activas la conexión automática) | Para reconocer el Bluetooth del coche y conectar sola. | «Permitir». |
| «Mostrar sobre otras apps» (Opcional) | Para abrir Android Auto con el móvil en segundo plano. | «Permitir». |
| «Fotos, vídeos, música y ubicación» (Opcional, «Auto extendido») | Para la galería, tu música y los paneles de conducción del coche. | «Permitir». |
| «Ubicación todo el tiempo» (Recomendado, «Auto extendido») | Para que los datos del coche sigan con el móvil bloqueado (ver [Qué ves y cómo se maneja](#qué-ves-y-cómo-se-maneja)). | «Abrir»: explica el porqué y abre la página de Android; elige «Permitir todo el tiempo». Si aún no tiene la ubicación, la pide antes. |

> [!IMPORTANT]
> **«Ajuste restringido» al activar la accesibilidad.** En Android 13 o superior, a las apps instaladas desde un APK
> Android no les deja activar la accesibilidad a la primera. Si al activar «Qonecta+ táctil» sale «Ajuste
> restringido»:
>
> 1. Pulsa el segundo botón de la fila, «Info. de la app» (o ve a Ajustes › Aplicaciones › Qonecta+).
> 2. Toca el menú ⋮ (arriba a la derecha) › **«Permitir ajustes restringidos»** y confírmalo. Esta opción aparece
>    después de haber intentado activarla una vez.
> 3. Vuelve, pulsa «Activar» y enciende «Qonecta+ táctil».
>
> Si la fila dice «Activada pero sin funcionar (Android la paró)», apágala y vuelve a encenderla.
>
> ¿Prefieres no pasar por esto? Mira [Sin accesibilidad](#sin-accesibilidad-arranque-manual-del-servidor-de-android-auto).

**Cómo activar el modo desarrollador de Android Auto** (la misma guía que muestra la app):

1. Pulsa «Abrir AA». Si no aparece, pulsa antes «Comprobar».
2. Baja hasta el final de los ajustes de Android Auto.
3. Toca **10 veces «Versión»** y acepta el aviso.
4. Vuelve a Qonecta+: se comprueba solo.

<!-- captura: ajustes de Android Auto con «Versión» al final -->

Con la conexión «Punto de acceso del móvil», debajo de la lista aparece además «Cómo conectar el coche a la zona Wi-Fi»
(sección 4).

Pulsa **«Terminar»**. Si falta algo obligatorio, el aviso «Aún falta» te lo dice: puedes «Volver» o «Terminar
igualmente» y completarlo más tarde.

> [!NOTE]
> Al terminar el asistente, y cada vez que abres Qonecta+ ya configurada, **la app empieza a conectar sola** (es como
> pulsar «Conectar») y espera al coche hasta 5 minutos (o lo que diga «Esperar al coche», si es más). Con Android Auto
> 17.4 o superior verás un momento la capa
> «Arrancando Auto…»: no toques nada. Si no estás en el coche, pulsa «Desconectar».

### Sin accesibilidad (arranque manual del servidor de Android Auto)

Si no quieres (o no puedes) activar la accesibilidad, elige **«Ajustes de imagen» › «Avanzado ▾» › «Arranque del
servidor de Android Auto» › «Manual (sin accesibilidad)»**, o pulsa «Arranque manual» en la fila «¿Sin accesibilidad?»
de la «Comprobación». Con «Auto» y «Auto extendido» Qonecta+ ya no la usa para nada: la accesibilidad pasa a
«Opcional» («Solo para el modo automático») y sale la fila «Servidor de Android Auto».

> [!IMPORTANT]
> **El servidor de Android Auto sigue atendiendo mientras esté encendido, siempre que las conexiones se cierren con
> orden.** Qonecta+ cierra la suya siempre así (Desconectar, fin del viaje, cambio de perfil de imagen), así que **no
> hace falta reiniciarlo entre viajes**. Lo que sí lo bloquea es una conexión **cortada a medias** (algo que se conecta y
> se va sin decir nada, o una sesión que se corta de golpe): desde ese momento acepta conexiones pero no contesta a
> nadie hasta que lo pares y lo vuelvas a iniciar. Por eso Qonecta+ **no lo comprueba antes de conectar** (comprobarlo
> sería justo eso): lo dice el primer intento de verdad con el coche.

1. Arranca tú el servidor: «Abrir AA» › ⋮ (arriba a la derecha) › **«Iniciar servidor de la unidad principal»**. Si no
   ves esa opción, activa antes el modo desarrollador (10 toques en «Versión»). Si el menú dice «Parar servidor unidad
   principal», ya está encendido: no hace falta tocarlo. Al reiniciar el móvil (o al actualizarse Android Auto) puede
   apagarse: entonces hay que volver a arrancarlo.
2. Pulsa «Conectar» (o deja que arranque solo por Bluetooth o por cable). Cuando el coche conecta, Qonecta+ lanza
   Android Auto y espera a que **conteste** (como mucho 6 s). Con el servidor encendido funciona también **con el móvil
   bloqueado**: sin desbloquear ni automatizar nada.
3. Si no contesta (apagado, o bloqueado por una conexión cortada a medias), verás la notificación **«Arranca (o vuelve
   a arrancar) el servidor de Android Auto»** y la fila «Auto» (y el widget) dirá «Esperando al servidor de Android
   Auto». Tócala: Android Auto › ⋮ › «Parar servidor» (si aparece) y ⋮ › «Iniciar servidor de la unidad principal», y
   vuelve. Qonecta+ lo reintenta solo cada 5 s mientras el coche esté conectado; en cuanto Android Auto contesta, la
   notificación se quita sola.
4. Lo demás, como con el automático: si el coche se va, 30 s de vídeo vivo y después Android Auto en pausa; al vencer
   «Esperar al coche» (o con «Desconectar») Qonecta+ cierra Android Auto con orden. Lo único que no hace es apagar el
   servidor (sin accesibilidad no puede): **se queda encendido, y el viaje siguiente lo vuelve a usar sin reiniciarlo**,
   también con el móvil bloqueado, mientras siga encendido.

Lo que cambia, y por qué el automático sigue siendo el **recomendado**:

- Hay que arrancarlo a mano cuando esté apagado (tras reiniciar el móvil, por ejemplo) y, si alguna vez se bloquea,
  pararlo y volver a iniciarlo.
- **Se queda encendido** hasta que lo pares tú, y escucha en toda la red: en una **Wi-Fi pública**, cualquier aparato de
  esa red podría intentar conectarse a él (y, si se conecta y se va sin más, dejarlo bloqueado). Páralo cuando no vayas
  a usarlo.
- El modo «App» (una app concreta en el coche) sigue necesitando la accesibilidad para los toques.

> [!TIP]
> **Instalar con Obtainium suele evitar el paso de «ajustes restringidos».** Obtainium instala con el instalador por
> sesiones de Android y, en Android 13 y 14, así la accesibilidad se suele poder activar a la primera. En Android 15 o
> superior no está garantizado.

### Versiones de Android Auto

Desde la 17.4, Qonecta+ arranca Android Auto a través de su «servidor de la unidad principal» de desarrollador, y cada
versión nueva de Android Auto puede cambiarlo (los textos de su menú ⋮ o cómo atiende la conexión). Con qué versiones
se ha probado:

| Android Auto | Estado |
|---|---|
| 17.7.x | **Probada** con Qonecta+ (octubre de 2026) |
| 17.9.x | **Probada** con Qonecta+ (octubre de 2026): decenas de viajes por Wi-Fi Direct y por cable sin problemas |
| 18.0.x | **Probada** con Qonecta+ (noviembre de 2026): 20 sesiones por Wi-Fi Direct sin problemas |
| 17.8, 18 y posteriores | **Sin probar todavía.** Otros proyectos (Open Headunit) cuentan que con la 17.8 la conexión se corta a los 1-2 s |

La «Comprobación» lo dice en la fila «Android Auto 17.x» (probada / sin probar todavía), y el log lo apunta al arrancar
(`androidAuto=…`) y en cada sesión (columna `aa_version` de `sessions.csv`).

**Recomendado: desactiva la actualización automática de Android Auto.** Play Store › busca «Android Auto» › ⋮ (arriba a
la derecha) › quita «Habilitar actualización automática». Así una versión nueva no te deja sin imagen en el coche de un
día para otro; actualiza a mano cuando se haya probado.

Si una versión nueva deja de funcionar:

1. **«Qonecta+ no encuentra el botón del servidor»**: Android Auto ha cambiado su menú. Toca «Abrir AA» y arráncalo a
   mano (⋮ › «Iniciar servidor de la unidad principal», o como se llame ahora), o toca «Arranque manual» para no
   depender de la accesibilidad (ver [Sin accesibilidad](#sin-accesibilidad-arranque-manual-del-servidor-de-android-auto)).
2. **«Android Auto se conecta y se corta a los pocos segundos»** (dos cortes seguidos en menos de 10 s): borra la caché
   de Android Auto (Ajustes › Aplicaciones › Android Auto › Almacenamiento › **Borrar caché**; no hace falta borrar los
   datos) y para e inicia su servidor (⋮). Qonecta+ lo reintenta solo, como mucho cada 10 s.
3. Si sigue, **exporta el log** (sección 8) y mándalo: lleva la versión de Android Auto y, una vez, lo que Qonecta+ vio
   en su menú (los textos del menú, sin datos personales), que es lo que hace falta para adaptarlo.

> [!WARNING]
> **Volver a una versión anterior de Android Auto no es «Desinstalar actualizaciones».** En muchos móviles la copia de
> fábrica de Android Auto es solo un esqueleto (1.x) que no sirve para Qonecta+: hay que instalar a mano el APK de la
> versión probada (17.9.x o 17.7.x) que corresponda a tu móvil (arquitectura y versión de Android) y después desactivar la
> actualización automática, o Play Store la volverá a subir.

---

## 4. Uso en el coche

### La pantalla principal

<!-- captura: pantalla principal de Qonecta+ -->

- Arriba, el modo y la conexión (por ejemplo «Auto extendido · Punto de acceso del móvil») con el botón «Cambiar», y
  el menú ⚙.
- El interruptor «Conectar al detectar el Bluetooth del coche».
- La tarjeta «Estado». Arriba, el panel «En directo»: dos cifras grandes, los **fps** (imágenes por segundo) y los
  **Mbps** (Mbit/s) del vídeo que llega al coche, cada una con una barra que se llena según lo que da tu perfil de
  imagen (con «Coche», 30 fps). El punto de «En directo» parpadea mientras llega vídeo; sin vídeo, las cifras muestran
  «—». Debajo, una fila para cada parte de la conexión:

| Fila | Qué te dice |
|---|---|
| «Coche» | «Desconectado», «Buscando…», «Encontrado, conectando…», «Conectado» (con el tamaño de la pantalla del coche) o «Reconectando… (Android Auto en espera)». |
| «Red» | «Zona Wi-Fi activa (…)», «Zona Wi-Fi apagada: actívala», «Wi-Fi Direct: buscando el coche» o «Wi-Fi Direct: en el grupo del coche (…)». Si la zona Wi-Fi está apagada, al tocar la fila se abren sus ajustes. |
| «Imagen» | El vídeo que se está enviando al coche. |
| «Auto» | El estado de Android Auto y, si no arranca, por qué (por ejemplo «No arranca: desbloquea el móvil»). |
| «Requisitos» | «Todo listo» o «Faltan N cosas». Al tocarla se abre la «Comprobación». |

- Un texto de ayuda y el botón grande «Conectar» / «Desconectar».

### Paso a paso con «Punto de acceso del móvil» (recomendado con «Auto»)

1. **Activa la zona Wi-Fi del móvil**, mejor en 5 GHz y sin apagado automático.
2. **Solo la primera vez:** en el coche, ve a Ajustes › Wi-Fi y elige la zona Wi-Fi de tu móvil. Después el coche se
   une solo.
3. **Abre la app de espejo** en la pantalla del coche.
4. **Abre Qonecta+** con el móvil desbloqueado. Empieza a conectar sola; si la tenías abierta y desconectada, pulsa
   «Conectar». Con Android Auto 17.4 o superior verás un momento «Arrancando Auto…».
5. La fila «Coche» pasa a «Encontrado, conectando…» y después a «Conectado». **Android Auto aparece en la pantalla del
   coche.**
6. **Bloquea el móvil** y déjalo en un sitio fresco. La imagen sigue llegando al coche con la pantalla apagada.

> [!CAUTION]
> Con la zona Wi-Fi activa, **el coche podría usar tus datos móviles.**

**Con «Wi-Fi Direct»:** deja la zona Wi-Fi apagada y el Wi-Fi encendido, abre la app de espejo en el coche y luego
Qonecta+. La fila «Red» pasará de «Wi-Fi Direct: buscando el coche» a «Wi-Fi Direct: en el grupo del coche (…)».

> [!IMPORTANT]
> Si QDLink está instalada en el móvil, **fuerza su detención antes de conectar**. Si está abierta, ocupa el puerto que
> necesita Qonecta+ y el coche no la encuentra.

### Conexión por cable USB

Como la app original del coche, Qonecta+ puede llevar la imagen **por cable** en vez de por Wi-Fi: el coche pone el
móvil en «modo accesorio» y la sesión de siempre va por el cable. **Probado en el C10 (2026-10-06): 5 minutos a 40 fps,
sin un solo corte**, y además el móvil carga. Tras muchos viajes, es la conexión recomendada para «Auto extendido».

1. Usa un **cable de datos** (no uno solo de carga) y conéctalo al **puerto USB de datos** del coche (el de la música o
   de Android Auto/CarPlay, no uno solo de carga).
2. Abre la app de espejo en la pantalla del coche.
3. Si el coche pone el móvil en modo accesorio, Android abre Qonecta+ sola. Si **QDLink** también está instalada,
   Android puede preguntar **qué app abre «QDriveLink»**: elige **Qonecta+** y **«Siempre»** (o desinstala QDLink).
4. La fila «Red» dice «Cable USB: Neusoft QDriveLink 1.0» y el coche conecta como siempre.
5. **Si el coche no contesta** (la imagen no llega en unos segundos), **desenchufa y vuelve a enchufar el cable**: el
   coche solo habla en los primeros segundos tras enchufarlo, y si Qonecta+ no tenía aún el cable (por ejemplo, porque
   Android preguntó qué app abrirlo), se pierde esa ocasión.

- **No hace falta la zona Wi-Fi.** Con el cable puesto, **el cable tiene prioridad**: aunque la conexión elegida sea
  otra, Qonecta+ deja el Wi-Fi en pausa y, al quitar el cable, vuelve a él. Para usar solo el cable, elige «Cable USB»
  con «Cambiar».
- Quitar el cable es como si el coche se fuera (vídeo vivo 30 s y luego Android Auto en pausa); al volver a enchufarlo
  se reanuda al instante.
- **Si el puerto USB del coche se cuelga a mitad de viaje** (deja de leer y no se recupera), Qonecta+ sigue sola por
  **Wi-Fi Direct** hasta el final del viaje, con el aviso «El cable se ha caído: sigo por Wi-Fi Direct» en el móvil y en
  el coche (en su pantalla con «Auto extendido», por voz con «Auto»); el viaje siguiente vuelve al cable, y para volver
  antes elige «Cable USB» en el widget o con «Cambiar». Solo con el Bluetooth del coche conectado; se quita en ⚙ ›
  Ajustes › «Conexión» › «Pasar a Wi-Fi Direct si el cable se cae».
- **Si el cable no funciona con tu coche** (dos viajes seguidos acaba en Wi-Fi Direct sin una sola sesión de más de un minuto), los viajes siguientes empiezan ya por **Wi-Fi Direct**, con el aviso «El cable no funciona con este coche: Qonecta+ usa Wi-Fi Direct» una sola vez; la conexión elegida no cambia, y el cable se vuelve a probar si lo eliges en «Cambiar» o en el widget, a los 7 días o al actualizar la app.

**Si no funciona**, exporta el log ([sección 8](#8-exportar-el-log-para-pedir-ayuda)) justo después de enchufar el
cable y envíanoslo, con la hora. Buscamos las líneas **`HQL/USB`**: qué dice Android del cable (`USB_STATE`), si el
coche puso el móvil en modo accesorio y con qué nombre (fabricante, modelo y versión). Con eso sabremos si el C10 lo
admite.

### Qué ves y cómo se maneja

- **«Auto»:** Android Auto a pantalla completa.
- **«Auto extendido»:** un panel a la izquierda, del lado del conductor, con «Auto», «Coche» (pestañas Ruta,
  Conducción, Viajes, Instrumentos, Eficiencia y Estado), «Fotos», «Vídeos», «Web», «TV», «Radio», «Juegos» y «Ajustes». Con
  Android Auto en pantalla, el panel se recoge solo a los pocos segundos (también en Fotos, TV, Juegos…); toca el borde del lado del panel para que vuelva.
  Fotos, vídeos, web, TV y juegos son **solo para cuando el coche está parado**.
- **Pantalla partida («Auto extendido»):** en «Coche», «Guía», «Web», «Vídeos» y «TV», el botón «Partir pantalla» del panel
  pone Android Auto a la izquierda, junto al panel, y esa pantalla a la derecha. El botón ⇄, debajo, los cambia de
  lado (esa pantalla junto al panel y Android Auto a la derecha) sin cortar Android Auto, y se queda guardado. Con «Coche» tienes los instrumentos
  (consumo, batería, autonomía, próxima parada) junto a Android Auto, y vale en marcha, sin aviso. Android Auto se queda con algo más de la mitad, lo
  justo para que Google Maps se pueda mover y buscar. Cada lado responde a sus toques. «Pantalla completa» la deja sola
  otra vez. Dura mientras sigas conectado al coche. La primera vez de cada conexión sale un aviso que hay que aceptar:
  se recomienda usarla con el coche parado, y se usa bajo tu responsabilidad. En el T03 no está: su pantalla es
  demasiado estrecha para partirla.
- **Teclado del coche** (Web, buscar destino, nombres): números arriba y, abajo, «#+=» con todos los símbolos (cualquier
  contraseña se puede escribir) y «äé» con acentos y diéresis (ä ö ü ß, á é í ó ú, ç, ã…; tras uno vuelve solo a las
  letras). ⇧ pone en mayúscula la siguiente letra; con dos toques seguidos se quedan fijas (⇪). ⌫ mantenido sigue
  borrando. Encima de las teclas ves lo que escribes, también en los campos de las webs; en una contraseña, puntos y la
  última letra un momento.
- **Sección «Coche»** (estimado con los sensores del móvil y servicios abiertos; con la cuenta de Leapmotor, también
  con datos reales del coche: ver [Datos reales del coche](#datos-reales-del-coche-cuenta-leapmotor)):
  - «Ruta»: destino, llegada, energía y consumo previstos; el perfil de elevación coloreado por la pendiente (en verde
    las bajadas, donde se recupera energía), el viento por tramos, los cargadores y la batería prevista; la batería al
    llegar en un anillo (indica tu % con «−5»/«+5»), el tiempo en el destino y los cargadores junto a la ruta («Ir»
    abre la navegación de Google Maps).
    - **Buscar destino:** busca solo mientras escribes (al parar un momento, desde 3 letras), con el buscador de
      direcciones de Android (el de Google) y Photon (OpenStreetMap) a la vez: direcciones con número y sitios
      («gasolinera», «Mercadona Alcalá»), cada uno con los km a los que está. Cada tecla se ilumina al pulsarla y lo
      escrito se ve también encima del teclado. Con la caja vacía salen tus **destinos recientes**. «Hablar» busca lo
      que digas (el reconocimiento de voz del móvil; necesita el permiso de micrófono).
    - **De dónde sale la previsión:** bajo las fichas, lo que suben y bajan los km que faltan y lo que cuestan esas
      cuestas («Lo que falta sube 90 m y baja 20 m: +0,5 kWh»). Con la cuenta de Leapmotor, la línea a trazos sobre las
      barras es **la media de tu coche** (lo que dice su historial: ver [Datos reales del
      coche](#datos-reales-del-coche-cuenta-leapmotor)) y la previsión se ajusta a tu consumo real; al llegar se ve
      «previsto … · real …».
    - **Filtrar cargadores:** «Filtrar» tiene tres pestañas. En **«Cargadores»**, la potencia mínima (cualquiera, 22,
      50, 100, 150, 200 o 300 kW), el voltaje y las **redes**: arriba las que hay en tu ruta, con cuántos cargadores
      tiene cada una, y debajo las de tu país de la A a la Z (más las que hay en casi toda Europa: Tesla, Ionity, Shell,
      Lidl); «Ver redes de otros países» enseña el resto. Sin ninguna marcada valen todas. **«Plan de carga»** tiene con
      cuánto llegar, hasta cuánto cargar, cargar en el destino, la comida, la voz y el navegador, y **«Favoritos y
      vetados»**, los cargadores que has marcado. Se guarda, y los rayos del perfil también lo siguen.
    - **De dónde salen los cargadores:** en España, del **registro oficial** de puntos de recarga (Ministerio para la
      Transición Ecológica, publicado por la DGT en nap.dgt.es): la potencia y el **voltaje** de cada uno. Se descarga
      en el móvil una vez por semana (unos 3 MB). Lo que falta en el registro (hay operadores que no han dado de alta
      todos sus puntos) se completa con OpenStreetMap, sin repetir los que ya están; fuera de España, todo sale de
      OpenStreetMap, donde la potencia o la red pueden faltar. **En Alemania**, los rápidos salen del registro oficial de
      la Bundesnetzagentur (Ladesäulenregister), con su potencia y sus enchufes (sin voltaje: se usa el típico de cada
      red). Pesa unos 55 MB, así que se baja solo con Wi-Fi, una vez al mes y solo en los móviles que han planificado
      alguna ruta por Alemania; mientras, OpenStreetMap. **En Suiza**, salen de la Oficina Federal de Energía (ich-tanke-strom.ch), con su potencia y **cuántos puntos hay libres en directo**: «Libres ahora: 3 de 4» en verde, «todos ocupados» en ámbar o «fuera de servicio» en rojo, en la lista, en «Cerca de mí» y en las paradas del plan; el plan no usa un sitio con todos sus puntos fuera de servicio. Pesa poco (~1 MB): se baja una vez por semana cuando una ruta pasa por Suiza o buscas cargadores allí, y el estado se mira cada 3 minutos mientras tanto. La app elige el registro por dónde pasa la ruta, no por el
      idioma del móvil. **«Cargadores en ruta»** abre la lista con el distintivo
      de cada red, el km, la potencia, el voltaje («350 kW · 920 V») y los enchufes.
    - **Cargadores cerca de ti:** «Cerca de mí» (junto a «Filtrar») busca los cargadores a 5, 10, 25 o 50 km de donde
      estás, sin ruta, de más cerca a más lejos: eliges la red («los Wenea cerca de mí») y la potencia mínima, y ves a
      cuánto están, su potencia, su voltaje, los enchufes y los puntos, con «Ir».
    - **Navegar con Google Maps o Waze:** en «Filtrar» › «Plan de carga» › «Navegar con» (si Waze está instalado). El
      botón de guiar y los «Ir» abren el elegido. Waze no admite paradas intermedias: «Ir con las paradas» te lleva a la
      siguiente.
    - **Plan de carga (gratis, como ABRP):** si no llegas con el margen, la Ruta dice **dónde parar y hasta cuánto
      cargar** entre los cargadores del filtro: el mejor cargador rápido del último tramo al que llegas y solo lo que
      hace falta (el C10 carga más despacio por encima del 50 %: mejor dos paradas cortas que una larga hasta el 100 %).
      Cada parada lleva el km, con cuánto llegas, hasta cuánto cargar y los minutos; la línea de la batería sube en cada
      parada. «Ir con las paradas» abre Google Maps con ellas (hasta 3). En «Filtrar» › «Plan de carga» eliges con
      cuánto llegar (10-30 %) y hasta cuánto cargar como mucho (70-100 %); si con algo más del máximo llegas al destino,
      carga eso en vez de hacer otra parada a pocos km del final. En un REEV no hay plan: el generador pone lo que
      falte.
    - **Cambiar una parada:** cada parada del plan lleva «Cambiar»: salen los otros cargadores de ese tramo a los que
      llegas, con cuánto llegas y cuánto cambia el tiempo parado («+5 min parado», «paradas: 1 → 2»). «Usar esta» la
      fija **para este viaje** (📌) y el plan se rehace desde ella; si el consumo cambia y ya no llegas, elige otra y te
      avisa. «Quitar mi elección» vuelve a la del plan. Al cambiar de destino se olvida; para preferir siempre un
      cargador, márcalo con ★.
    - **Añadir una parada de carga:** debajo de las paradas, **«Añadir parada de carga»**: eliges un cargador que
      conoces (por ejemplo, para comer mientras cargas) aunque el plan no lo necesite. Lo buscas por nombre, red o sitio
      (con «Buscar el sitio cerca de la ruta» sale lo que cae a menos de 8 km de la ruta) o lo eliges de la lista de todos
      los cargadores a lo largo de la ruta, con su km, potencia, a cuánto queda de la ruta y con cuánto llegas. El plan
      carga ahí (📌 «Añadida por ti», con cuánto llegas y hasta cuánto cargas) y rehace las paradas de antes y de después.
      Si no llegas a ella ni con una parada antes, el plan lo dice («No se llega a …») y la deja fuera. «Quitar» la
      deshace. Viaja con **«Usar en el próximo viaje»** al coche, y se olvida al cambiar de destino.
    - **800 V (C10 de 81,9 kWh):** la batería grande es de 800 V y en los cargadores de 400–500 V carga, pero a la
      mitad. El plan para en los de 800 V (o de 150 kW o más, que casi siempre lo son aunque el registro no lo diga) y
      deja los de 400–500 V de reserva: la lista los marca en ámbar («470 V: tu coche de 800 V carga aquí a la mitad»)
      y el plan dice cuántos hay por el camino. Los Supercharger de Tesla en España son de 400–500 V.
    - **Precio ad hoc (Alemania):** allí cada cargador lleva lo que cuesta pagar en el momento, sin contrato
      («0,59 €/kWh ad hoc», con lo que se cobre aparte: «+0,24 €/min desde el min 30», «+0,50 € por carga»), y cada
      parada del plan, lo que costaría («≈ 24 € esta parada»). Es el precio que publica cada operador por ley (datos
      AFIR de la Mobilithek, reunidos por Ladekönig), al día una vez al día y con sus franjas horarias. En «Filtrar»
      › «Cargadores» › «Precio ad hoc máximo» pones un tope (0,50, 0,60 o 0,70 €/kWh): el plan no para en los que
      cuestan más; los que no publican su precio siguen la opción de incluir o no los que no dicen sus datos. Se
      piden solo las zonas de la ruta o del buscador en Alemania (unos pocos KB cada una).
    - **Carga en directo:** con la cuenta de Leapmotor, al enchufar se ve encima de la ruta un bloque con los kW, el % y
      el objetivo («54 % → 64 %»), la hora a la que estará lista y con cuánto llegas a la siguiente parada o al destino;
      si cargando un poco más te ahorras la siguiente parada, lo dice («Hasta 85 % te ahorras la parada de Lleida: +7
      min aquí, −23 min allí»). La curva compara lo que va dando (línea llena) con lo que debería admitir tu coche en
      ese cargador (discontinua), y avisa si carga mucho más lento de lo esperado. Al llegar al objetivo: **«Ya puedes
      seguir»** con sonido en el móvil y, si estás en el coche, voz y una tarjeta verde. El móvil sigue vigilando
      **aunque se apague la pantalla del coche** (te vas a tomar algo), también la carga lenta en casa (una lectura cada
      5 min): una notificación fija con el %, la hora y una barra hasta el objetivo (sin plan, el 80 % en carga rápida y
      el 100 % en la lenta), que se quita sola al desenchufar. En Android 16 es un **Live Update**: arriba del todo, y,
      según el móvil, con el % en la barra de estado o en la Now Bar de Samsung. En el móvil, **Viajes** muestra arriba
      «Cargando ahora»: el %, los kW, a qué hora llega al objetivo y al 100 %, lo cargado, lo que cuesta y la curva.
      Cada carga se guarda en el móvil (kW reales, % y minutos) para ir conociendo la curva real del coche.
    - **El plan se rehace solo durante el viaje:** con la cuenta de Leapmotor compara lo que baja tu batería de verdad
      con lo previsto para esos km y ajusta lo que queda («Ajustado a lo que gastas en este viaje: +12 %»). Las paradas
      elegidas se mantienen mientras llegues a ellas con margen; si te vas quedando sin batería (o te sobra), el plan
      cambia y **te avisa**: una tarjeta ámbar en el panel del coche (también encima de Android Auto) con «Ir» (Google
      Maps con las paradas nuevas) y «Ruta», el botón «Coche» en ámbar y **un aviso por voz** («Plan de carga cambiado.
      Gastas un 12 % más de lo previsto. Nueva parada: …»). La voz se quita en «Filtrar» › «Plan de carga» › «Avisar por
      voz si cambia el plan». Mientras cargas no avisa (lo has decidido tú).
  - «Conducción»: la próxima maniobra en grande, con una barra que se vacía hasta el giro, los carriles y la maniobra
    de después; la velocidad con la señal del límite, el rumbo, la altitud, la pendiente y el sol hasta la puesta.
  - «Viajes»: el viaje en curso y los guardados, con su recorrido, consumo, desnivel y coste; los km de los últimos 14
    días y los récords. **Pulsa un viaje** y se abre en grande: el recorrido sobre un mapa (OpenStreetMap), la salida,
    la llegada y **las paradas** (2 minutos o más en el mismo sitio, con su duración, la hora y el km), y sus cifras.
    Las paradas se saben en los viajes desde la 0.2.7. **El fantasma:** si repites un camino (sales del mismo sitio y
    vas por el mismo sitio), «En curso» te dice en directo cuánto vas por delante o por detrás de tu mejor vez hasta
    donde estás («Fantasma: 1:20 por detrás de tu mejor vez»), y el viaje más rápido de cada camino repetido lleva
    «Récord de ruta».
  - «Instrumentos»: velocímetro con **la señal del límite en grande** debajo de la cifra (con un aro ámbar si vas por
    encima y rojo si pasas de un 10 %) y la máxima, fuerzas G con la estela de los últimos segundos y los picos,
    inclinación y una nota de suavidad (0-100) según los tirones al acelerar, frenar y girar. Debajo de los km/h, el **cronómetro 0-50 y 0-100 km/h**: se pone solo al salir desde parado y, con el GPS del móvil, acierta a una o dos décimas.
  - **El límite de velocidad** (Conducción e Instrumentos) sale de OpenStreetMap: el de la vía en tu sentido o el de su
    zona («DE:urban», «AT:rural»…). Donde no lo tiene, se supone el general del país por el tipo de vía (España,
    Portugal, Alemania, Austria, Suiza, Italia, Francia, Países Bajos, Bélgica y Luxemburgo) y pone «estimado». En la
    Autobahn sin límite sale la señal de fin de limitación, sin colores; con paneles variables, no sale ninguna. Las
    carreteras de tus trayectos se guardan en el móvil (60 días): en los de siempre, el límite sale aunque los
    servidores de OpenStreetMap estén saturados. Si no se sabe, no sale ninguna señal (mejor que una equivocada).
  - «Eficiencia»: la potencia de los últimos 2 minutos (en verde lo que se recupera), el consumo ahora, del viaje y
    medio, en qué se va la energía, el coste del viaje, el CO₂ que no ha salido por un tubo de escape y un consejo.
  - «Estado» (con la cuenta de Leapmotor): la batería, la autonomía, la carga, las presiones, las puertas y el
    cuentakilómetros reales del coche, con la edad del dato; las presiones, sobre **un C10 en 3D que giras con el dedo**
    (las puertas y el maletero abiertos se ven abiertos, en ámbar). Sin cuenta, dice cómo configurarla.
  - **Con el móvil bloqueado: «Ubicación todo el tiempo».** Ruta, Conducción, Viajes, Instrumentos y Eficiencia usan el
    GPS del móvil. Si la ubicación de Qonecta+ es solo «Permitir mientras se usa la app», Android solo le da el GPS
    con Qonecta+ a la vista o si el enlace pasó a primer plano con Qonecta+ delante. Cuando arranca sin ella (la
    conexión automática por Bluetooth, el widget, el arranque de Android Auto…), al bloquear el móvil la pantalla del
    coche sigue y los sensores de movimiento también, pero la velocidad, la ruta, el viaje y el consumo se paran hasta
    desbloquear. Qonecta+ lo recupera solo en cuanto lo ves con el móvil desbloqueado, pero para no depender de eso la
    «Comprobación» recomienda en «Auto extendido» **«Ubicación todo el tiempo»**: «Abrir» › «Permitir todo el tiempo»
    (o Ajustes › Aplicaciones › Qonecta+ › Permisos › Ubicación). En «Auto» no hace falta. Qonecta+ solo usa el GPS
    con el enlace en marcha o las pantallas «Coche» abiertas.
  - **Sin GPS, sin números congelados.** Con más de 5 s sin posiciones, la velocidad dice «—» y los paneles dicen «GPS
    en pausa · móvil bloqueado (activa la ubicación «todo el tiempo»)» (o «sin GPS», por ejemplo en un túnel). Cuando
    vuelve, el tramo sin posiciones se suma al viaje en línea recta, a su velocidad media, en vez de contar como si el
    coche hubiera estado parado.
- **Pantalla táctil:** funciona como en Android Auto, con **multitáctil** de hasta 3 dedos (por ejemplo, pellizcar para
  hacer zoom en el mapa).
- **Botones del volante:** reproducir/pausa, siguiente y anterior funcionan a través del **Bluetooth del coche**, sin
  emparejar nada más.
- **Sonido:** música e indicaciones salen del móvil por el **Bluetooth del coche**, así que el móvil tiene que estar
  conectado a él como siempre. Las llamadas van por el manos libres del coche.

### Cortes y reconexión automática

- Si la conexión con el coche se corta un momento, la fila «Coche» dice «Reconectando… (Android Auto en espera)» y la
  imagen vuelve sola, normalmente en menos de un segundo, **sin reiniciar Android Auto** (con el motor QDAuto, el que
  viene por defecto).
- Si el coche **desaparece más rato** (por ejemplo, porque lo apagas en una parada corta), a los 30 segundos Qonecta+
  deja de enviar imagen y pone **Android Auto en pausa**, pero **sigue escuchando al coche** durante «Esperar al coche»
  (**5 minutos** por defecto; se cambia en «Ajustes de imagen» › «Avanzado»). La notificación dice «Esperando al coche ·
  Android Auto en pausa». Si el coche vuelve en ese tiempo, la imagen sale **al instante**, sin desbloquear el móvil ni
  pulsar nada.
- Pasado «Esperar al coche», Qonecta+ cierra Android Auto y la conexión. **El servidor de Android Auto se queda
  encendido para el próximo viaje**: así Android Auto arranca aunque el móvil esté bloqueado. Se apaga solo si el móvil
  se conecta a una Wi-Fi sin contraseña (cafeterías, áreas de servicio…), o al cerrar si ya estás en una; lo cambia
  Ajustes › «Conexión» › «Servidor de Android Auto encendido entre viajes». Con el arranque manual del servidor se queda
  siempre encendido ([Sin accesibilidad](#sin-accesibilidad-arranque-manual-del-servidor-de-android-auto)). Para volver
  a usar Qonecta+, pulsa «Conectar», o déjalo en manos de la conexión automática por Bluetooth.
- Si pulsas «Conectar» y en **5 minutos** (o «Esperar al coche», si es más) no aparece ningún coche, Qonecta+ se para
  sola. Mientras el coche se siga anunciando, aunque no llegue a conectar, la espera vuelve a empezar.

### El vídeo se adapta al enlace

La radio entre el móvil y el coche no siempre lleva los 5 Mbit/s que pide el C10: con el coche lejos del móvil, en
2,4 GHz o con interferencias, la imagen iba a saltos y con retraso. Ahora, con los perfiles «Coche», «Automático»,
«Medio» y «Muy bajo» (los que recodifican en el móvil):

- Qonecta+ mide el enlace diez veces por segundo (datos pendientes de enviar y tiempo de ida y vuelta) y, si se
  atasca de verdad (medio segundo seguido con datos acumulados o con el tiempo de ida y vuelta disparado), **baja el
  bitrate** (×0,75 cada vez, como mucho hasta la mitad de lo que pide el coche: 2,5 Mbit/s en el C10); si aun así sigue
  atascado, baja a **24 fps**. Cuando el enlace lleva 3 segundos limpio vuelve rápido (primero los fps, luego +25 % de
  bitrate cada 3 s): del mínimo a lo que pide el coche en unos 12 s. Las retransmisiones sueltas de la Wi-Fi no
  cuentan (son normales).
- Lo que no cabe en el enlace se descarta en el móvil antes de acumular retraso (como mucho ~150 ms en cola).
- Si el coche deja de leer un momento pero sigue hablando (heartbeats, toques), la sesión aguanta hasta **20 s** antes
  de darla por perdida (antes, 10 s), tirando el vídeo viejo y mandando una imagen fresca en cuanto puede.

En el log (sección 8) lo ves como `enlace: congestión (outq 96 KB 300 ms, retrans +21) → bitrate 3.6 Mbit/s`,
`enlace: enlace limpio 5 s → bitrate 4.1 Mbit/s`, y en el resumen de cada sesión `enlace: bitrate mín. 2.5 Mbit/s ·
congestiones 4`.

### Al terminar el viaje

- Apaga el coche (Qonecta+ se cierra sola cuando vence «Esperar al coche», a los 5 minutos por defecto) o pulsa
  «Desconectar» para cerrarla ya. Sin tocar el móvil: en el coche, Ajustes › Conexión › «Desconectar» (pide un segundo
  toque), o el botón de ajustes rápidos, que vale con el móvil bloqueado. Si solo quitas el cable, el viaje se guarda
  igual; la app se cierra al vencer «Esperar al coche».
- Si el móvil estaba bloqueado al cerrarse, verás la notificación «Auto en espera hasta que desbloquees el móvil
  (después se cierra solo)». **Desbloquea el móvil una vez** para que se cierre del todo: verás unos segundos «Cerrando
  Auto…» (sección 9). Si vuelves al coche antes de desbloquearlo y tienes la conexión automática por Bluetooth, Android
  Auto vuelve al instante, sin pasar por «Cerrando Auto…». Con el arranque manual no hace falta: Android Auto se cierra
  ya y su servidor sigue encendido.
- «Cerrando Auto…» y «Arrancando Auto…» duran unos segundos. Si algo los atasca, desaparecen solos a los 15 s; si el
  servidor de Android Auto pudo quedar encendido, verás «El servidor de Android Auto sigue encendido · Tocar para
  apagarlo»: tócala con el móvil desbloqueado.
- Apaga la zona Wi-Fi si no la necesitas.

### Diario del viaje

En la pestaña «Viajes» del móvil › «Recorridos», abre un viaje y pulsa **«Postal del viaje»**: una imagen con la
fecha, los km y el tiempo, el trazado con las paradas, el consumo, el coste, el desnivel, hasta tres fotos que
hiciste con el móvil durante el viaje y los sitios que te contó la Guía del camino. Primero la ves; «Sin fotos» las
quita, y «Compartir» la manda a donde quieras. No sale del móvil si no la compartes. Tras un viaje de 50 km o más, un
aviso discreto te la ofrece.

### Informe del mes

Tu mes en cifras, en la pestaña «Viajes» del móvil › «Ver el informe». Con ‹ y › pasas de un mes a otro.

- **Arriba:** «Tu octubre con el C10» con los km, el consumo medio (kWh/100 km), la energía y lo gastado. Cada cifra
  lleva su cambio frente al mes anterior: en verde si mejora y en ámbar si empeora.
- **Lo que te ahorras** frente a un coche de gasolina, con el consumo y el precio de la gasolina de los ajustes del viaje.
- **Cargas:** cuántas, los kWh en casa y en rápida, la más rápida y lo que costaron (las guarda la carga en directo).
- **Con el coche parado:** lo que perdió la batería en el mes.
- **Destacados:** el viaje más eficiente, el más largo y el día con más km.
- **«Compartir»:** una imagen solo con las cifras, sin lugares ni rutas.
- **El día 1** (hasta el 7) llega un aviso con el mes que acaba de terminar.

Los viajes son los del coche (cuenta de Leapmotor) si su historial cubre el mes entero, y si no, los que grabó la app.
La nube solo guarda 35 días, así que cada mes se guarda resumido en el móvil. El primer mes sale sin comparación.

### Planificar la ruta en el móvil (pestaña «Ruta»)

La quinta pestaña de la app del móvil, **«Ruta»**, hace en casa lo que la pestaña Ruta del coche: planificas el viaje y
las cargas antes de subir al coche.

- **A dónde:** escribe la dirección con el teclado del móvil y pulsa Buscar (o toca Casa, Trabajo, un guardado o un
  reciente). Puedes añadir hasta 3 **paradas intermedias** y marcar **ida y vuelta**.
- **Salida:** desde donde está el móvil o desde Casa; la **batería al salir** es la de la nube de Leapmotor con su
  antigüedad («Nube de Leapmotor, hace 2 h: 74 %»), y con un toque eliges 80, 90 o 100 % u otra (sin cuenta, la que
  indicaste en el coche). La **hora**: «Ahora», «Hoy a las…» o «Mañana a las…»: el tiempo y el viento de cada tramo son
  los de esa hora.
- **«Calcular ruta»:** los km, las horas conduciendo y cargando, con cuánto llegas, el consejo de velocidad, cada parada
  de carga (km, con cuánto llegas, hasta cuánto cargar, minutos y lo que cuesta si se sabe) con **«Cambiar»**, como en
  el coche, y el mapa. Sin el coche no hay tráfico: los tiempos se ajustan con Google Maps al salir.
- **«Ir con las paradas»** abre Google Maps ya. **«Usar en el próximo viaje»** la guarda (una sola, 48 h): al conectar
  en «Auto extendido», el coche pregunta **«¿Usar la ruta que planificaste?»**; con «Sí» la recalcula con la batería
  real y los tiempos de Google, abre Maps con las paradas y te dice si el plan ha cambiado («Ayer: 1 parada de carga;
  hoy: 2»); con «No» se descarta. En «Auto», al conectar no se abre nada solo: sale una notificación en el móvil
  (Android Auto también la enseña) con **«¿Usar la ruta que planificaste?»**, el destino y las paradas de carga; **«Ir
  con las paradas»** abre Google Maps con las paradas tal y como salieron en el móvil y **«No»** la descarta. Si no
  respondes, se quita sola al desconectar del coche o cuando caduca la ruta.

### Guía del camino («Auto extendido»)

Te cuenta lo que merece la pena cerca de la carretera: castillos, catedrales, pueblos con historia, embalses, sierras…
Lo saca de Wikipedia, en el idioma de la app.

- **Cómo se enciende:** no sale de serie. En el coche, «Ajustes» › «Botones del panel lateral» › «Guía» (Sí). Desde
  entonces, «Guía» está en el panel.
- **Qué ves:** una tarjeta con la foto, el nombre, a cuánto y a qué lado queda («2,8 km · a la derecha») y un resumen;
  debajo, lo que viene más adelante. «Contar» lo lee en voz alta y «Llévame» abre la navegación hasta allí. Al tocar un
  sitio de la lista, pasa a la tarjeta.
- **Voz:** con «Voz» encendido (arriba a la derecha), cuenta solo los sitios más destacados que tienes a menos de 5 km
  por delante, cada uno una vez y como mucho uno cada 4 minutos. Nunca habla encima de una llamada, de las indicaciones
  del navegador ni de otro aviso, y la música baja un momento mientras habla. Mientras habla sale «Parar»,
  que la corta al momento. «Sin voz»: solo las tarjetas (y corta lo que esté contando).
- **Trivial:** «? Trivial» (arriba) hace preguntas de tres respuestas sobre los sitios de alrededor, para los que
  van en el coche: de qué siglo es, qué es (un pueblo, un monumento, un embalse…), cuál está más cerca y cuál tiene
  más visitas en Wikipedia. La buena se pone en verde y, con «Voz», lo dice en voz alta; lleva la cuenta de
  aciertos. «Volver a la guía» lo cierra.
- **Parado:** tras un minuto parado (por ejemplo, cargando), enseña lo que tienes cerca a pie, con los minutos andando.
- **Pantalla partida:** con «Partir pantalla», la guía va junto a Android Auto, en una columna, y vale en marcha, sin
  aviso.
- Funciona mientras la guía está abierta, sola o junto a Android Auto. Necesita la posición del GPS y muy pocos datos
  móviles. Textos y fotos: Wikipedia y Wikimedia Commons (CC BY-SA).

### Karaoke («Auto extendido»)

La letra de lo que suena en Android Auto (Spotify, YouTube Music…), sincronizada con la canción. Sale de LRCLIB
(lrclib.net).

- **Cómo se enciende:** no sale de serie. En el coche, «Ajustes» › «Botones del panel lateral» › «Karaoke» (Sí).
- **Parado:** la letra entera, con la línea de ahora resaltada y avanzando sola.
- **En marcha:** solo la línea de ahora y la siguiente, grandes y quietas, para no distraer.
- Arriba, la portada, el título y anterior / pausa / siguiente.
- Necesita el «Acceso a notificaciones» (el mismo que «Leer la ruta de Google Maps», en el menú ⚙ del móvil). Si una
  canción no tiene letra sincronizada, sale el texto sin tiempos; si no hay ninguna, lo dice.
- Con «Partir pantalla» va junto a Android Auto; como el resto del ocio, mejor con el coche parado.

### Compañero de voz (IA) («Auto extendido»)

Habla con Claude (de Anthropic) en el coche: conversación, curiosidades, preguntas o cuentos para los niños en los
viajes largos. Tocas el micrófono, hablas y la respuesta, corta, se oye en voz alta y se ve en la pantalla.

- **Cómo se configura:** en el móvil, menú ⚙ › «Compañero de voz (IA)»: pega tu clave de API de Anthropic
  (console.anthropic.com › API Keys; se guarda cifrada en el móvil) y, si quieres, «Más rápido y barato» (Claude Haiku
  5.5 en vez de Claude Opus 5.5). En el coche, «Ajustes» › «Botones del panel lateral» › «Compañero» (Sí).
- **Lo que cuesta:** cada pregunta se cobra en tu cuenta de Anthropic, alrededor de 1–2 céntimos con Opus y mucho
  menos en el modo rápido.
- **Lo que se manda:** lo que dices, con la hora, la batería y la autonomía del coche; tu posición, nunca. El
  registro de la app no guarda lo que dices ni lo que contesta.
- Tocar mientras habla lo calla; «Nueva conversación» empieza de cero (cada 12 preguntas empieza otra sola). Necesita
  Android 8 o superior y datos móviles.

### Conexión automática: «Conectar al detectar el Bluetooth del coche»

Con este interruptor, Qonecta+ se pone a esperar al coche en cuanto el móvil se conecta a su Bluetooth, sin que abras
la app.

1. Actívalo en la pantalla principal.
2. En el aviso «Conexión automática», escribe un texto que contenga el **nombre Bluetooth del coche** (viene
   `Leapmotor_BT`; no distingue mayúsculas) y pulsa «Guardar». Si tu coche tiene el Bluetooth con otro nombre, no hace
   falta cambiarlo: tras la primera sesión con el coche, Qonecta+ lo reconoce por su dirección.
3. Concede el permiso de Bluetooth y quita las restricciones de batería cuando te lo pida. Si no, Android no la deja
   arrancar en segundo plano.

Después:

- Si el Bluetooth se va sin haber llegado a conectar con el coche, Qonecta+ se para. Si se va después de una sesión
  (apagas el coche), sigue esperando al coche hasta que vence «Esperar al coche».
- Si Android Auto seguía en pausa (vuelves antes de que venza «Esperar al coche», o se quedó aparcado con el móvil
  bloqueado), la imagen sale al instante, **sin desbloquear el móvil**.
- Si Android no la deja arrancar en segundo plano, verás la notificación «Coche detectado · Toca para conectar
  Qonecta+». Tócala.
- Si hay que arrancar Android Auto y el móvil está bloqueado, verás la notificación **«Desbloquea el móvil para iniciar
  Android Auto»**. Desbloquéalo (con el coche parado): Qonecta+ lo arranca sola, sin abrir la app (verás un momento
  «Arrancando Auto…»).

### Widget y botón de ajustes rápidos

Para conectar sin abrir la app:

- **Widget «Qonecta+»** (pantalla de inicio): menú ⚙ › «Añadir widget a la pantalla de inicio», o mantén pulsado un
  hueco libre de la pantalla de inicio › Widgets › Qonecta+. Ocupa 4x2 y se puede reducir hasta 2x2.
  - El **botón grande** hace lo mismo que «Conectar» / «Desconectar» en la app: si falta algo obligatorio, abre la
    «Comprobación». Su color dice el estado: gris apagado, ámbar buscando o esperando al coche, verde con imagen en el
    coche (con los fps y los Mbit/s, al día cada 5 s) y rojo si hay un problema (por ejemplo, QDLink abierto).
  - Abajo, la **conexión**: «Zona Wi-Fi», «Wi-Fi Direct» o «Cable USB». Toca otra para cambiarla; con Qonecta+ en
    marcha se cambia en el acto, sin reiniciar Android Auto. Si el cable del coche está puesto y en uso, sigue teniendo
    prioridad: la conexión elegida es a la que vuelve al quitarlo.
  - Arriba, el **modo** («Auto» / «Extendido»). Con Qonecta+ en marcha, cambiarlo reconecta el vídeo y Android Auto,
    como al guardar otro perfil de imagen.
  - En 2x2 quedan el botón, el estado y el icono de la conexión: tócalo para pasar a la siguiente.
  - «HEADQLINK» abre la app sin conectar. El widget solo se actualiza cuando cambia algo: no gasta batería en segundo
    plano.
- **Botón «Qonecta+» de los ajustes rápidos** (Android 8+): con Android 13+, menú ⚙ › «Añadir botón a los ajustes
  rápidos»; si no, abre los ajustes rápidos, toca el lápiz (editar) y arrástralo. Al tocarlo conecta o desconecta (para
  conectar con el móvil bloqueado, primero pide desbloquearlo); manteniéndolo pulsado se abre la app. Debajo dice el
  estado («Buscando el coche…», «30 fps · 4,8 Mbit/s»…).

---

## 5. Ajustes útiles

Todo está en el menú ⚙ de la pantalla principal, un panel que sube desde abajo. Arriba está «Coche virtual» y abajo
«Diagnóstico». En medio, grupos que se despliegan al tocarlos (cada uno dice cuántas opciones tiene):

- **Coche:** «Comprobación», «Ajustes de imagen» y «Datos del coche».
- **Contenido del modo extendido** (solo en «Auto extendido»): «Lista de TV», «Lista de radio», «Marcadores web» y «Home Assistant».
- **Juegos** (solo en «Auto extendido»): «Carpeta de juegos».
- **App:** «Buscar versión nueva», «Idioma», «Añadir widget a la pantalla de inicio» y «Añadir botón a los ajustes
  rápidos» (Android 13+).

### «Ajustes de imagen»

<!-- captura: Ajustes de imagen -->

**«Perfil de imagen».** La app marca con «Recomendado» el que mejor va con tu móvil. En móviles potentes es «Coche».

| Perfil | Qué hace |
|---|---|
| «Automático (…)» | Sigue al recomendado para este móvil. **Es la mejor opción si no sabes cuál elegir.** |
| «Coche» (recomendado) | Lo que pide el coche: 30 fps (60 con «Fluidez») y unos 5 Mbit/s. Resolución completa si el móvil aguantó fresco en los viajes anteriores y 720p si se calentó; en marcha solo baja a 720p si se calienta (reconecta: 2-4 s en negro). En el panel sale un cartel con la resolución, los fps y la temperatura del móvil. El que menos calienta a resolución completa. |
| «Máximo (cable)» | Para el cable: 60 fps a resolución completa y la imagen más nítida (H.264 High, codificador al máximo). Por Wi-Fi, 30 fps. El que más calienta el móvil. Si el coche se queda en negro, vuelve a «Coche». |
| «Muy alto» | Por cable, 60 fps a resolución completa con el mínimo retraso (codificador al máximo). Por Wi-Fi, 30 fps. Calienta bastante. |
| «Alto» | Por cable, 60 fps a resolución completa sin forzar el móvil (algo más de retraso que «Muy alto»). Por Wi-Fi, 30 fps. |
| «Medio» | 720p a 45 fps constantes, sin forzar el móvil. |
| «Básico» | 720p a 30 fps y poco bitrate: más ligero que «Coche». |
| «Muy bajo» | 720p a 20 fps y muy poco bitrate: lo mínimo para la batería y la conexión. |

Si estás conectado, al guardar otro perfil el coche y Android Auto se reconectan solos en unos segundos.

> [!TIP]
> Si en una versión anterior elegiste «Muy alto» a mano, se queda así. Cámbialo a «Automático» o a «Coche»: es lo que
> evita que el móvil se caliente (sección 6).

**«Fluidez».** Solo cuenta con los perfiles «Coche» y «Automático»:

- «30 fps · menos calor (recomendado)»: lo que pide el coche (30 fps y unos 5 Mbit/s en el C10). Es lo que menos
  calienta el móvil.
- «60 fps · máxima fluidez»: 60 fps y entre 8 y 12 Mbit/s, como el HeadQLink original (el C10 los acepta). La imagen
  va más fluida, pero el móvil se calienta más: si llega al estado térmico «moderado», Qonecta+ baja solo a 30 fps
  (sección 6). Si estás conectado, al guardar el coche y Android Auto se reconectan solos; si no, vale para la próxima
  sesión.

**«Imagen 2K (experimental)».** Solo en Auto extendido y en pantallas de 14,6 pulgadas (C10, B10). El coche pide la imagen
a 1920 de ancho y la estira a los 2560 de su pantalla, por eso se ve algo borrosa. Con esto se la mandamos ya a 2560. Viene
apagada. La primera vez, el coche pregunta «¿Se ve bien la imagen 2K?»:

- Si la ves nítida y sin cortes, pulsa «Sí, dejarla».
- Si no tocas nada en 25 segundos (por ejemplo, porque se queda en negro), vuelve sola la de siempre.

Pruébala con el coche parado y mejor por cable: el móvil se calienta más, y si se calienta mucho baja sola a 720p. No cuenta
con los perfiles que van a 720p. En el T03 no está: su pantalla es de 1024 de ancho y no da más.

**Otras opciones de «Ajustes de imagen»:**

- «Ocultar el panel lateral tras unos segundos (Auto extendido)»: activada por defecto.
- «Mantener la pantalla del móvil encendida (más calor y batería; si no, se apaga como siempre y la proyección sigue)»:
  desactivada por defecto. **Déjala desactivada** salvo que la necesites.
- «Protección térmica»: qué hace Qonecta+ cuando Android avisa de que el móvil se calienta (sección 6).
  - «Normal (recomendada)»: baja a 30 fps en «moderado» (solo si la sesión va a 60), a 24 fps en «grave» y a 20 fps en
    «crítico», siempre con menos bitrate.
  - «Suave»: solo baja el bitrate; los fps no bajan de 30 salvo en «crítico» (20 fps). Para quien prefiere la fluidez
    aunque el móvil vaya más caliente.
  - «Apagada»: no cambia nada, solo lo anota en el log.

  Se aplica en el acto, sin reconectar.
- «Avanzado ▾» › «Motor de protocolo»:
  - «QDAuto (recomendado)»: el motor por defecto, con reconexión sin reiniciar Android Auto y adaptación al calor.
  - «Original de headqlink»: el motor del HeadQLink original, como **plan B** si QDAuto te da problemas.

  El cambio «se aplica al volver a conectar»: pulsa «Desconectar» y luego «Conectar».
- «Avanzado ▾» › «Esperar al coche»: «1 min», «5 min (recomendado)» o «15 min». Es lo que Qonecta+ sigue escuchando al
  coche, con Android Auto en pausa, después de perderlo (sección 4). Más tiempo = vuelve al instante tras paradas más
  largas; menos = el servidor de Android Auto se apaga antes. Vale ya para la próxima parada.
- «Avanzado ▾» › «Arranque del servidor de Android Auto»: «Automático (accesibilidad) · Recomendado» o «Manual (sin
  accesibilidad)» (sección 3, [Sin accesibilidad](#sin-accesibilidad-arranque-manual-del-servidor-de-android-auto)).
  Vale en el acto.
- Ajustes › «Conexión» › «Servidor de Android Auto encendido entre viajes» (solo con el arranque automático; viene
  activado): el servidor no se apaga al terminar, y el viaje siguiente arranca Android Auto con el móvil bloqueado
  (encenderlo necesita los ajustes de Android Auto, que con el móvil bloqueado no se pueden manejar). Se apaga solo en
  una Wi-Fi sin contraseña (Android 12 o superior; en los anteriores no se puede saber y sigue encendido). Al reiniciar
  el móvil o actualizarse Android Auto se apaga, y la primera vez vuelve a salir «Desbloquea el móvil para iniciar
  Android Auto». Desactivado: se apaga al terminar cada viaje, como antes.
- El resto de «Avanzado» (fps, kbps, ancho, alto, perfil H.264, optimizaciones de latencia, freno) es para pruebas.
  Déjalo vacío o como viene.

### Ajustes desde el coche («Auto extendido»)

El botón «Ajustes» del panel del coche permite cambiar el perfil de imagen y la «Fluidez» («Aplicar · reconecta unos
segundos»), ocultar el panel solo y las optimizaciones de latencia, el «Precio de la electricidad» (€/kWh, para el coste
de los viajes; 0,20 de serie), y ver la conexión y el motor que se están usando. Úsalo solo con el coche parado.

«Combustible» (en el coche, Ajustes › Viaje; en el móvil, en Ajustes): «Precio de la gasolina» y «Precio del diésel»
(€/l; 1,60 y 1,50 de serie), «Comparar con» (gasolina o diésel) y el «Consumo del coche de comparación» (6,5 y
5,5 l/100 km de serie). Con ellos salen el ahorro frente a un coche de combustión (Eficiencia, informe del mes) y el
CO₂ que te ahorras; en el REEV, la gasolina que pone el generador cuenta siempre al precio de la gasolina.

«Moneda» (en el móvil, en Ajustes, encima de los precios): la de los precios y los costes. En «Automática», la del
país de tu SIM, que no cambia al viajar (con una SIM española en Suiza, sigue en euros); o eliges una: euro, franco
suizo, libra, coronas danesa, sueca, noruega e islandesa, esloti, corona checa, forinto o leu. Al cambiarla, los
precios que tenías se pasan con un cambio aproximado: revísalos.

«Color del panel lateral»: «Automático» (oscuro de noche y claro de día, como la pantalla del coche) o uno de 16 colores
fijos, que se queda igual de día y de noche. Se aplica al momento, y el texto del panel pasa a claro u oscuro para que
se lea.

Debajo, «Tono» y «Claro / oscuro» dan cualquier otro color, y «Transparencia» lo funde con el negro de la pantalla.
«Panel lateral a la derecha» pone el panel al otro lado, con Android Auto pegado al borde izquierdo. «Pantalla partida: Android Auto a la derecha» hace lo mismo que el botón ⇄
de la pantalla partida. «Botones del panel
lateral» elige cuáles se ven (Sí / No) y en qué orden (flechas); «Auto» y «Ajustes» van fijos. Con el panel reducido a
iconos, abajo salen el tiempo (un emoticono) con la temperatura exterior y la batería del móvil (cuando hay dato); la
hora no, porque ya la dan LeapOS y Android Auto. Y en la pantalla
principal del móvil, al salir una versión nueva aparece un aviso con sus novedades y «Descargar e instalar» (la app baja el APK y abre el instalador de Android; la
primera vez pide permitir a Qonecta+ instalar apps desconocidas); la primera
vez que arranca una versión recién instalada, se enseñan sus novedades. En el menú ⚙, «Buscar versión nueva» lo
comprueba al momento.

«Avisos de radar por voz» (activado de serie, salvo en Alemania y Suiza, donde la ley prohíbe al conductor usar avisadores de radar; allí van apagados mientras no los enciendas tú): al acercarte a un radar, «Radar a 700 metros, límite 80», una vez por
radar; y si a 400 metros o menos vas por encima del límite, «Vas a 95, límite 80». Los radares salen de
OpenStreetMap, así que puede faltar alguno.

«Volumen de los avisos de voz» (de 50 a 150 %, 100 de serie, en Ajustes > Viaje, junto a los avisos de radar): vale para radares, plan de carga, guía del camino y avisos del cable; por encima del 100 % se sube el volumen multimedia del móvil mientras habla y se devuelve después (en el coche cuenta también el volumen del propio coche).

### «Idioma»

«Idioma» (Android 13 o superior): «Idioma del sistema», «Español», «English», «Português (Portugal)», «Português
(Brasil)», «Italiano», «Français», «Deutsch» o «Nederlands». La interfaz del coche cambia al volver a conectar. En
Android 12 o anterior, la app usa el idioma del sistema.

### «Lista de TV» y «Lista de radio» («Auto extendido»)

Pega la URL de una lista M3U (en la de TV, también la JSON de TDTChannels: `https://www.tdtchannels.com/lists/tv.json`)
y pulsa **«Añadir lista»**: aparece arriba con un ✓. Si cierras con la URL pegada sin pulsarlo, se añade igual. También
puedes pulsar «Elegir archivo». Si no pones lista de radio, en el coche salen las emisoras populares: las más
escuchadas de tu país (el de la región del móvil o, si no la dice, el de la red móvil). En el coche, Radio ›
«Populares» › «Cambiar país» elige otro, y «Automático» vuelve al tuyo.
En una lista larga, la caja «Buscar emisoras…» del coche filtra mientras escribes con el teclado del panel (por nombre o grupo, sin importar mayúsculas ni acentos), «✕ Borrar» la vacía y «Orden» cambia entre el orden de la lista, A–Z y por grupos (se recuerda). En «Populares», además, busca lo escrito en todo el directorio radio-browser.info (primero las de tu país, luego las del resto del mundo). En Android Auto, la búsqueda y «pon X» por voz encuentran entre tus favoritas y recientes.

### «Mi música» (Radio, «Auto extendido»)

En el coche, Radio › «♪ Mi música» enseña las canciones del móvil (MP3, FLAC, OGG, M4A… las que Android tiene en
su biblioteca: carpeta Música, Descargas o un USB), por artista y álbum. Toca una y sigue con las demás;
«Aleatorio» las mezcla. Suena como la radio: sigue al cambiar de pantalla, con el mini reproductor del panel y los
mandos del volante. Necesita el permiso «Fotos, vídeos, música y ubicación» (Android 13 o superior).

Si la radio o «Mi música» sonaba cuando terminó la conexión con el coche (al apagarlo, por ejemplo), sigue sola al
volver a conectar; una canción, por donde iba. Si la habías parado, no. Vale en los dos modos: en «Auto» (sin el
panel), la emisora vuelve unos segundos después de conectar, cuando Android Auto ya está en el coche, y no si ya suena
otra música. Se quita en Ajustes › «Pantalla del coche» › «Seguir con la radio al conectar».

### La radio en Android Auto

Mientras suena la radio (o «Mi música») de Qonecta+, **Android Auto lo enseña como lo que está sonando**: la canción,
si la emisora la dice, o el nombre de la emisora, con su logo. Sus botones, y los del volante o los auriculares,
manejan entonces la radio (⏯, emisora anterior y siguiente) hasta que pones otra música (Spotify, la TV u otra app).
Lo mismo sale en la notificación del móvil y, por Bluetooth, en el cuadro del coche (el logo, solo si el coche enseña
portadas por Bluetooth). Entre las apps de música de Android Auto aparece **Qonecta+**, con tus emisoras **Favoritos**
(las de ★) y **Recientes**: toca una y suena. Qonecta+ **nunca pone la radio sola** al conectar: suena lo que eliges, y
lo que sonaba al apagar el coche solo si tienes «Seguir con la radio al conectar».

> [!NOTE]
> Para que Qonecta+ salga en Android Auto, activa una vez **«Fuentes desconocidas»** en los ajustes de desarrollador
> de Android Auto («Abrir AA» › ⋮ › ajustes de desarrollador), si no lo tienes ya: es la única forma de que Android
> Auto enseñe las apps instaladas fuera de Google Play. Sin eso la radio suena igual, pero Android Auto sigue
> enseñando la última app de música (por ejemplo, Spotify).

### «Marcadores web» («Auto extendido»)

Los accesos de la pantalla «Web» del coche (de serie, YouTube, Google, Wikipedia y Twitch). Añade los tuyos con
nombre y dirección, quítalos o cámbialos de orden con las flechas; «Los de serie» los deja como venían.

### «Home Assistant» («Auto extendido»)

Si tienes Home Assistant, pon la dirección de fuera de tu casa (Nabu Casa o tu dominio: en el coche el móvil va con
datos) y un token de acceso de larga duración (Home Assistant › tu perfil › Seguridad), y pulsa «Probar y guardar». En
el coche, el botón **«Home Assistant»** del panel lateral abre **tu panel completo**, con sus tarjetas, sin volver a
iniciar sesión (usa el mismo token). En «Mi panel en el coche» eliges otro panel (su ruta, como `lovelace/coche`, o pega
su dirección); vacío, el de siempre. Si además eliges elementos en el móvil (luces, enchufes, garaje, persianas,
escenas, sensores), «‹ Mis botones» los enseña en botones grandes y «▦ Mi panel» vuelve al panel; se recuerda lo último
que viste. El token se guarda cifrado; mientras el panel está abierto lo usa su página, y al cerrarlo se borra de ella.

Con 📌 junto a un elemento elegido lo **fijas en el panel lateral** del coche (hasta 3): un toque y se hace, sin dejar
Android Auto (el garaje al salir de casa). Las cerraduras y las puertas piden un segundo toque en 4 s. Al tocar un
botón, allí o en «Mis botones», sale un **✓ verde** si Home Assistant lo ha hecho, o una ✕ roja si no.

### «Acuario» (Juegos › Para la espera)

Para los niños, con el coche parado: peces de colores que nadan, burbujas, algas y rayos de luz. Al **tocar el agua**
cae comida y los peces van a comérsela; si tocas un pez, se asusta y sale disparado. «Otro pez» añade uno
(hasta 14).

### «Carpeta de juegos»: NES, Mega Drive, Super Nintendo y PlayStation («Auto extendido»)

Menú ⚙ › Juegos. Elige la carpeta del móvil donde tienes tus juegos: una sola carpeta para todas las consolas, y valen
tal cual los .zip (la app no lleva ninguno). En el coche, Juegos › NES, Mega Drive o SNES abren esa carpeta con sus
subcarpetas, cada uno con sus juegos (.nes; .md, .gen, .bin o .smd; .sfc o .smc; y los .zip que los llevan dentro). Toca un juego
para jugar, con botones táctiles o con un mando Bluetooth conectado al móvil. En la Mega Drive, X, A y B del mando son
A, B y C; LB, Y y RB son X, Y y Z (juegos de seis botones), y Select es Mode. En la Super Nintendo van por posición, como en su mando: A, B, X e Y del mando son B, A, Y y X, y LB y RB son L y R. Al empezar, en el móvil se abre «Mando
conectado al coche»: déjala delante para que el mando entero llegue al juego. Solo con el coche parado. Los juegos con
partida guardada la guardan solos. Los núcleos son los de RetroArch: Nestopia (NES), ClownMDEmu (Mega Drive), bsnes (Super Nintendo, con los chips de los cartuchos: Super FX, SA-1, DSP…) y PCSX ReARMed (PlayStation).

PlayStation (Juegos › PS1): los discos en .chd (lo mejor: un solo archivo y comprimido), .cue con sus .bin al lado, .pbp, .iso o una lista .m3u para los juegos de varios discos; también en un .zip. La primera vez el disco se copia al móvil (sale cuánto lleva); después arranca al momento. Se guardan los tres últimos discos jugados. No hace falta la BIOS de Sony: el núcleo trae la suya. Si tienes la tuya (scph1001.bin, scph5501.bin…), ponla en la carpeta de juegos (o junto al juego) y se usa esa. Algunos juegos la necesitan: sin ella, Gran Turismo se queda en negro al empezar la carrera. Los botones van por posición, como en su mando: A, B, X e Y del mando son ✕, ○, □ y △; LB y RB son L1 y R1, y los gatillos, L2 y R2. La partida se guarda en la tarjeta de memoria, como en la consola.

### «Diagnóstico»

- «Exportar log»: sección 8.
- «Sesiones»: las últimas sesiones con el coche, una por línea: cuándo, cuánto duró, por qué conexión, los fps, los
  cortes y cómo acabó. Para ver qué falló sin mandar el log.
- «Prueba sin Android Auto (patrón)»: muestra en el coche una imagen de prueba en lugar de Android Auto. Sirve para
  saber si falla la conexión o Android Auto. **Apágala al terminar.**
- «Opciones de prueba (QDAuto)»: para probar el motor. Lo normal es dejarlas como vienen. Entre ellas está «Espera a
  que vuelva el coche, en segundos (5-600; vacío = 30)».
- «Vista previa del modo extendido»: el panel del coche en el móvil (en horizontal), con un trayecto de demostración;
  se toca como en el coche. No se guarda nada y no está disponible con el coche conectado.

### Datos reales del coche (cuenta Leapmotor)

**Qué es.** Opcional. Con tu cuenta de Leapmotor, Qonecta+ lee de la nube de Leapmotor el estado de tu coche (batería
y autonomía, carga, presiones de los neumáticos, puertas, maletero y cierre, temperaturas y cuentakilómetros) y lo usa
en «Auto extendido»:

- **«Estado»** (la sexta pestaña de «Coche»): la batería en un anillo con la autonomía y los kWh que quedan; la carga
  (corriente alterna o carga rápida, con la potencia y lo que falta) o, sin enchufar, la potencia que sale o entra; la
  temperatura de la batería (con «Batería fría: menos carga rápida y menos regeneración» por debajo de 10 °C); las
  cuatro presiones sobre **un C10 en 3D** que se gira con el dedo, en ámbar la rueda baja (por debajo de 2,1 bar,
  0,3 bar o más por debajo de las demás, o con el aviso del propio coche); las puertas y el maletero abiertos (abiertos
  en el dibujo), el cierre, el cuentakilómetros y de cuándo es el dato. Las ventanillas no las da la nube. El 3D solo se
  dibuja mientras lo mueves (no calienta el móvil); sin WebGL sale el coche visto desde arriba.
- **«Mi coche»** (cuarta pestaña de la app del móvil, 0.3.10): tu coche como en la app de Leapmotor, pero aquí. Arriba
  la autonomía, la batería y si está cerrado con llave; en medio **el C10 en 3D** (se gira con el dedo; las puertas y
  el maletero abiertos se abren en el dibujo); debajo, la fila de órdenes **Abrir · Cerrar · Maletero · Clima ·
  Localizar** (las mismas del widget «Coche», con su confirmación: necesitan el PIN del coche guardado en «Datos del
  coche» y las órdenes activadas; sin ellas la fila sale apagada; cuando se sabe cómo está el coche, «Abrir» y «Cerrar» son un solo botón, aquí y en el widget: con el coche cerrado, «Abrir» con el candado en verde; abierto, «Cerrar» en rojo; si no se sabe, los dos) las tarjetas **«Carga»** (como el «Centro de carga» de Leapmotor: el % sobre una batería dibujada, el estado de la carga (sin enchufar, los km desde la última carga que vio Qonecta+), el botón **«Desbloquear el cable de carga»** mientras el cable está puesto, cargando o ya cargado (en el widget «Coche», «Localizar» pasa a ser «Cable» mientras tanto), y las últimas cargas que vio Qonecta+, con el % y el cargador) y **«Consumo»** (Semana / Mes / Año: km, energía, consumo por 100 km y el reparto Conducción / Clima / Otros, las mismas cifras que la app de Leapmotor, y los últimos viajes; «Todos los viajes ›» y «Todas las cargas ›» llevan a Viajes), y dos tarjetas que se despliegan: **«Clima»**
  (temperatura del habitáculo, el clima encendido desde aquí y el botón del clima) y **«Salud»** (las cuatro
  presiones, en ámbar la rueda baja o con aviso; puertas y maletero; temperatura de la batería; cuentakilómetros).
  Solo lee la nube mientras la pestaña está a la vista.
- **C10 REEV (autonomía extendida):** Qonecta+ lo reconoce solo (el coche manda su depósito) y pasa la batería a
  28,4 kWh. En «Estado», el **depósito** (%, litros exactos, autonomía con gasolina y autonomía total); en «Viajes», los
  **litros** de cada viaje y los L/100 km (con el generador parado, «0 L: todo eléctrico»), y el coste con la gasolina;
  en «Ruta», la batería no baja del 20 % (ahí entra el generador) y dice cuántos litros pondrá para llegar.
- **«Ruta»**: el % de ahora es el real (desaparecen «−5»/«+5») y la batería al llegar sale de él con la capacidad de tu
  variante. La **previsión del consumo** se ajusta a tu coche: parte del consumo real de tus viajes (su historial) y la
  afinan las rutas que terminas (al llegar compara lo previsto con lo que bajó la batería). La parte de las cuestas es
  física y no se toca: si lo que queda sube, la previsión sube aunque tu media sea menor.
- **«Eficiencia»**: el consumo del viaje es el real (lo que ha bajado la batería por su capacidad, entre los km del
  cuentakilómetros) en cuanto la batería ha bajado un 2 %; antes dice «aún poco consumo para medir». Junto a la
  potencia estimada sale la real si el dato es reciente. Desde ese momento, el coste del viaje sale de ese consumo real
  y «¿En qué se va la energía?» se ajusta a él: los porcentajes son los del modelo, salvo el clima y «otros» si el coche
  ya los ha subido. El coche no los sube en directo: llegan cuando para, y mientras tanto siguen siendo estimados. «Media
  viajes» usa el mejor dato de cada viaje: el del coche, el real o el estimado.
- **«Viajes»**: el consumo de cada viaje es **el que dice el coche** en su historial (marcado «COCHE»; el mismo que la
  app oficial de Leapmotor) o, si no está, el real de la bajada del % (marcado «REAL»); en «Récords», el total de los
  últimos 30 días según el coche.
- **Historial del coche:** la nube guarda tus viajes de las últimas semanas con los kWh (y en un REEV los litros) que
  mide el propio coche, y su consumo medio semanal. Qonecta+ lo lee cada 30 minutos como mucho (a los 3 y 12 minutos de
  terminar un viaje) y la media semanal cada 12 horas.

Cada cifra dice de dónde sale: «real · hace 40 s» (la edad del dato: la nube no va en tiempo real y, con el coche
apagado, da lo último que supo) o «estimado».

**Cómo se configura** (⚙ › «Datos del coche (cuenta Leapmotor)», Android 6 o superior):

1. **Certificado de cliente.** Es el mismo que pide la app LMB10; Qonecta+ no lo incluye ni lo proporciona. Pulsa
   «Importar certificado…» y elige en el selector de archivos app.crt y app.key: los dos a la vez (pulsación larga para
   marcar dos) o **uno detrás de otro** (dice cuál falta; «Empezar de nuevo» olvida lo elegido a medias), un .pem con
   los dos bloques o un .p12/.pfx (si tiene contraseña, la pide).
2. **Cuenta.** Tu correo y tu contraseña de Leapmotor, y «Entrar». La contraseña no se guarda.
3. **Coche.** Si la cuenta tiene uno, queda elegido; si tiene varios, elige el tuyo.
4. **Batería.** La nube no dice la variante: «C10 Life · 69,9 kWh», «C10 ProMax · 81,9 kWh», «C10 REEV · 28,4 kWh +
   gasolina» (se elige sola si el coche tiene depósito) u «Otra» (los kWh a mano). Sirve para pasar el % a kWh.
5. **«Leer estado ahora»** para comprobarlo: batería, autonomía, carga, presiones y la edad del dato.

Con «Auto extendido» en marcha (o la «Vista previa del modo extendido»), Qonecta+ lee el coche cada 2 minutos (90 s con
la sección «Coche» en pantalla, como LMB10); si el coche no ha subido nada nuevo (aparcado o dormido), cada 5 y luego
cada 15 minutos; si falla, a los 2, 5 y 10 minutos; y como mucho 400 lecturas al día (contando el historial), para no
abusar de una API no oficial. Se para al desconectar. «Usar los datos reales
del coche» lo apaga sin borrar nada.

**Cerrar el coche al alejarme** (opcional, apagado de serie; en «Datos del coche»). El C10 se cierra solo al alejarte;
el T03 no, y Qonecta+ puede hacerlo por ti (vale con cualquier modelo; con un T03 te lo sugiere en «Mi coche»). Cuando el
móvil pierde el Bluetooth del coche, espera un minuto (si en ese minuto vuelve el Bluetooth, no hace nada) y mira el
coche en la nube de Leapmotor:

- si ya está cerrado, encendido o en marcha, no hace nada;
- si está abierto con todas las puertas y el maletero cerrados, lo cierra y avisa «He cerrado el coche al alejarte», con
  un botón **«Abrir»** (pide desbloquear el móvil y confirmar); si el coche no lo confirma, «No he podido cerrar el
  coche», con **«Reintentar»**;
- **no lo cierra** si hay una puerta o el maletero abiertos («El coche sigue abierto», con cuál) ni si no consigue un
  dato fiable: la nube no contesta, la sesión ha caducado o el dato es de antes de alejarte («No he podido comprobar el
  coche: puede seguir abierto»). Nunca cierra a ciegas.

Necesita la cuenta de Leapmotor conectada y el PIN del coche guardado (se manda sin confirmar, como el plan de «Carga barata» y el calentamiento
de «Batería caliente para el cargador» si los activas, y solo cierra). Va por la nube: tarda unos segundos, el coche necesita cobertura (en un garaje sin cobertura, lo normal
es el aviso de que no ha podido comprobarlo) y el móvil, red. Una sola vez por alejamiento, con una lectura del tope
diario (dos si hay que comprobar el cierre).

Perder el Bluetooth no siempre es alejarse: el T03 lo apaga al quitar el contacto, así que el minuto cuenta aunque sigas
al lado del coche o el móvil se haya quedado dentro. Para eso está **«Solo si me he alejado de verdad»**, debajo del
interruptor (apagado de serie; necesita la ubicación «Permitir todo el tiempo»): Qonecta+ compara las posiciones del
propio móvil y solo cierra cuando te has movido unos 40 metros. Mientras lo mira (8 minutos como mucho) hay un aviso con
**«Cerrar ya»** y **«Esta vez no»**. Si no le consta que te hayas alejado (el móvil se ha quedado dentro, estás en casa con
el coche en la puerta o en un garaje sin señal), no lo cierra: avisa «El coche sigue abierto», con «Cerrar ya». Tu ubicación
no se guarda ni se manda. Ojo: no sabe dónde están las llaves; si te alejas con el móvil y ellas se quedan dentro, cierra.

**Carga barata** (en pruebas, opcional y apagada de serie; en ⚙ › «Carga barata»). Al enchufar el coche **en casa**,
Qonecta+ elige el tramo seguido más barato antes de tu hora de salida y programa la ventana de carga del coche por la
nube de Leapmotor.

- **Tarifa:** «PVPC (España, precios por hora)», leídos de Red Eléctrica (los de mañana salen por la tarde; hasta
  entonces la ventana es provisional y se recalcula sola); «Tres tramos (valle, llano y punta)», con tus precios y tus
  horas; o «Tarifa plana», con la que no hay hora barata y el coche carga al enchufar.
- **Ajustes:** «Hora de salida», «Objetivo de batería» (50–100 %) y «Potencia del cargador de casa».
- **Aviso** con la ventana, el coste y lo que ahorras, y el botón **«Cargar ya»** (quita la ventana y el coche carga).
  Por la mañana, otro con lo que ha costado. En «Mi coche» hay una tarjeta con el estado y, con PVPC, los precios por
  hora.
- **Tu plan vuelve a como estaba al desenchufar** (o con «Cargar ya», o al apagar la función). Si ya tenías una ventana
  puesta por ti en el coche, se respeta y no se toca nada.

Necesita la cuenta de Leapmotor conectada, el PIN del coche guardado y «Casa» guardada en la pestaña Ruta (el coche
tiene que estar a menos de 300 m). Solo con carga lenta (CA). El enchufado se detecta con la comprobación de fondo
(cada 15 minutos o más), así que la ventana puede tardar unos minutos en ponerse; el coche carga mientras tanto.

**Batería caliente para el cargador** (en pruebas, opcional y apagada de serie; en ⚙, junto a «Carga barata», y en el
coche en Ruta › «Filtrar» › «Plan de carga»). Si el plan de la ruta lleva una **parada de carga rápida** (de continua,
40 kW o más) y fuera hace **menos de 15 °C**, unos **25 minutos antes de llegar** Qonecta+ pide al coche por la nube de
Leapmotor que caliente la batería, para que cargue rápido desde el primer minuto (con la batería fría, la carga rápida va
mucho más lenta). Lo avisa en la pantalla del coche («Calentando la batería para el cargador de … · llegas en 24 min»)
y por voz (si está puesto «Avisar por voz si cambia el plan»), con un botón **«Cancelar»**.

- Una sola vez por parada. No se manda si la batería ya está caliente o calentándose, si llegarías con menos del 10 %
  (calentar gasta batería) ni si faltan menos de 5 minutos. La temperatura es la del tiempo que se ve en el panel (sin
  ella, la prevista en la parada).
- **Se apaga sola** si la llegada se retrasa 20 minutos o más (un atasco, otro plan), si la parada sale del plan, si el
  viaje acaba lejos de ella o si pasan 20 minutos de la hora prevista sin llegar. Al enchufar a la carga rápida ya no
  hace nada más.
- Necesita la cuenta de Leapmotor conectada y el PIN del coche guardado (se manda sin confirmar). Si el coche contesta que
  no tiene la función (puede pasar con el T03), se apaga para ese coche y lo dice una vez.

**Privacidad y seguridad.**

- Solo lectura, con una excepción opcional: las **órdenes del widget «Coche» y de la pestaña «Mi coche»** (cerrar, abrir, maletero, clima,
  localizar y desbloquear el cable de carga), y solo si guardas el PIN del coche en «Datos del coche» → «5 · PIN del coche» y activas allí las órdenes
  desde el widget (el PIN es el de la app de Leapmotor; se guarda cifrado en el móvil y nunca va al log). Sin PIN,
  Qonecta+ **nunca manda órdenes al coche**, y no existe ninguna otra (ni el límite ni la programación de la carga). Cada orden se confirma
  antes de mandarla (salvo, si los activas, «Cerrar el coche al alejarme», que solo cierra, el plan de «Carga barata» y
  el calentamiento de «Batería caliente para el cargador», que se avisa con «Cancelar»); «Olvidar PIN» lo borra.
- Tus datos van **solo a los servidores de Leapmotor**. No se lee ni se guarda la posición del coche.
- El certificado, la sesión y el historial de viajes se guardan **cifrados** con una clave del Android Keystore, fuera
  de las copias de seguridad. La contraseña no se guarda: si la sesión caduca, «Estado» lo dice y se vuelve a entrar en el móvil.
- El servidor de Leapmotor usa un certificado de su propia autoridad. Qonecta+ comprueba que su clave es la conocida;
  si algún día cambia, no se conecta hasta que la aceptes en el móvil (hazlo solo en una red de confianza).
- En el log: el correo enmascarado (c\*\*\*@e\*\*\*.com) y una línea por lectura (%, autonomía, carga, kW, km y
  latencia), sin tokens, VIN ni posición.
- «Cerrar sesión y borrar datos» borra de este móvil el certificado, la sesión y los ajustes de la cuenta.

> [!WARNING]
> Usa una **API no oficial** de Leapmotor: puede dejar de funcionar en cualquier momento, y Qonecta+ no tiene relación
> con Leapmotor. Con el **C10 REEV**, el consumo real por la bajada del % no sirve cuando el generador carga en marcha:
> ahí manda el historial del coche y su contador de gasolina.

El protocolo viene de **[LMB10](https://github.com/txurtxil/LPB10)**, de **txurtxil** (GPL-3.0). Las señales del
depósito de los REEV y el historial de viajes, de **[leapmotor-mate](https://github.com/ProtossBlaster/leapmotor-mate)**
(ProtossBlaster), y el consumo semanal, de **[leapmotor-api](https://github.com/markoceri/leapmotor-api)** (markoceri),
los dos AGPL-3.0.

---

## 6. Calor y batería

Proyectar a la vez vídeo, Wi-Fi y GPS calienta el móvil. En la primera prueba larga, con el perfil «Muy alto» a
60 fps, el S25 Ultra llegó en 15 minutos al estado térmico «grave» de Android y después al «crítico». Por eso esta
versión trae tres cambios:

1. **Perfil «Coche»:** envía 30 fps y el bitrate que pide el C10 (unos 5 Mbit/s). Es justo lo que muestra el coche:
   más no se ve mejor y calienta más.
2. **Pantalla del móvil apagada:** la pantalla se apaga como siempre y la proyección sigue. La opción «Mantener la
   pantalla del móvil encendida» viene desactivada.
3. **Adaptación térmica automática** (Android 10 o superior y motor QDAuto; con «Básico» en el modo «Auto» no actúa,
   porque ese perfil no recodifica):

| Estado térmico de Android | «Protección térmica» Normal (recomendada) | «Suave» |
|---|---|---|
| Normal o ligero | Nada: los fps y el bitrate de la sesión. | Nada. |
| Moderado | A **30 fps** si la sesión va a 60 por «Fluidez» (a 30, los mismos fps) y al 80 % del bitrate. | Solo el bitrate al 80 %. |
| Grave | Baja a **24 fps** y como mucho **3,5 Mbit/s**. | **30 fps** como mucho y 3,5 Mbit/s. |
| Crítico o peor | Baja a **20 fps** y como mucho **3 Mbit/s**. | Lo mismo: 20 fps y 3 Mbit/s. |

Sube de nivel en el acto. Vuelve a lo normal cuando el móvil lleva **30 segundos seguidos** más fresco. Lo hace sin
cortar la sesión ni reiniciar Android Auto, y sin avisos: solo notarás la imagen algo menos fluida. Queda anotado en el
log. Con «Protección térmica» en «Apagada» no cambia nada (solo lo anota). Si además el enlace va justo, manda el tope
más bajo de los dos (calor o enlace).

**Anticipación** (Android 11 o superior): además del estado, Android da una previsión del margen térmico. Si durante 20 segundos se acerca al límite (0,85), la imagen baja a 45 fps (si iba a 60) y al 90 % del bitrate; si se acerca más (0,92), a 30 fps y al 80 %. Así el móvil no llega a «grave» y no hay bajones bruscos. Vuelve paso a paso tras un minuto más fresco. Con «Apagada», tampoco actúa.

**Carga y calor:** por encima del 80 % la carga es lo que más calienta. Si el móvil carga por encima del 80 % con la batería a 39 °C o más, Qonecta+ avisa (una vez al día) de que actives «Proteger batería» (carga hasta el 80 %), con un botón a los ajustes de batería.

**Consejos**

- Usa el perfil «Automático» o «Coche».
- **Bloquea el móvil** en cuanto aparezca Android Auto.
- Evita el **sol directo**: no lo dejes en el salpicadero ni pegado al parabrisas.
- Mejor un **soporte ventilado o con ventilador**, por ejemplo en la rejilla del aire acondicionado, que una bandeja
  cerrada. Si el cargador inalámbrico lo calienta mucho, cárgalo por cable.
- Mientras proyectas, **no grabes vídeo en 4K**, no juegues ni uses otras apps pesadas en el móvil.
- Quítale una funda gruesa en verano.
- En viajes largos, lleva el móvil cargando; si puede ser, por cable.

---

## Preguntas frecuentes

**Después de actualizar, ¿por qué tengo que volver a activar la accesibilidad?**
Android (y algunos fabricantes) desactiva los servicios de accesibilidad de una app cuando se actualiza desde un APK.
Desde la 0.2.62, si pasa, Qonecta+ te avisa con una notificación que abre el ajuste; también lo ves en ⚙ › «Comprobación»
› «Activar». Es un momento: enciende «Qonecta+ táctil» y listo.

**Al instalar dice «La aplicación no se ha instalado debido a un conflicto con un paquete».**
Tienes otra app con el mismo identificador firmada con otra clave: casi siempre el HeadQLink original. Desinstálala
(perderás sus ajustes) y vuelve a instalar Qonecta+.

**Al desconectar, el móvil parece reiniciarse (se queda en negro un momento y recarga el escritorio).**
Era el «modo coche» de Android: al salir de él, Android recarga todas las apps. Desde la 0.2.62 Qonecta+ no lo usa.
Si lo quieres de vuelta, «Ajustes de imagen» › «Avanzado» › «Modo coche de Android al proyectar».

**La música suena más baja que con un dongle.**
Con Qonecta+ el audio va por el Bluetooth del coche, no por el cable. Sube al máximo el volumen multimedia del móvil y
regula con el del coche. Si sigue bajo, en las Opciones de desarrollador del móvil activa «Inhabilitar volumen absoluto». Y en Ajustes › Sonido
tienes **«Volumen extra»**: sube hasta el 300 % todo lo que suena en el móvil mientras está conectado al coche (música, voz
de Maps, radio y vídeos); al desconectar, vuelve al sonido normal.

**En el T03 todo se ve enorme.**
Desde la 0.2.55 Android Auto se ajusta solo a las pantallas pequeñas. Si lo quieres más pequeño o más grande, «Ajustes
de imagen» › «Tamaño de Android Auto» (también desde el coche, en Ajustes › Imagen).

**Con el perfil «Máximo (cable)» la pantalla del coche se queda en negro o con fallos.**
Es el formato H.264 High, que no todos los coches aceptan. Vuelve a «Coche», o quédate en «Máximo» con «Avanzado» ›
«Perfil H.264» › «Baseline».

**No sale la ruta ni los cargadores.**
Casi siempre es que el servicio que da las alturas del terreno estaba saturado. Desde la 0.2.60 la ruta sale igual
(sin contar las cuestas, y lo avisa). Si no sale nada, comprueba que el móvil tiene datos.

**En la TV faltan Antena 3, laSexta, Cuatro…**
No tienen emisión abierta por internet, así que ninguna lista M3U los trae. Con la lista JSON de TDTChannels
(`https://www.tdtchannels.com/lists/tv.json`) los de Mediaset abren la web de su directo, y salen los canales de YouTube.

**Con el mando Bluetooth, la pantalla del móvil se enciende con cada botón.**
Lo hace Android, y una app no puede impedirlo. Desde la 0.2.60, durante el juego el móvil muestra una capa negra con el
brillo al mínimo para que no pase; tocar el móvil la quita.

**¿Puedo apoyar el proyecto?**
Qonecta+ es gratis y sin anuncios. Si te resulta útil, puedes invitarme a un café en
[Ko-fi](https://ko-fi.com/charlysev) (con tarjeta o PayPal) o con [PayPal](https://www.paypal.me/CharlysEV); también
desde la app, en «Acerca de y créditos». ¡Gracias!

**¿Cómo pido ayuda?**
Exporta el log (sección 8) y cuenta qué pasó y a qué hora. No lleva contraseñas, direcciones ni lo que escribes.
Para avisar de un fallo o proponer algo, abre un aviso («Issue») en [github.com/CharlysEV/qonecta/issues](https://github.com/CharlysEV/qonecta/issues). Es público: el log, mejor por privado.

---

## 7. Solución de problemas

Empieza siempre por el menú ⚙ › «Comprobación»: cada fila en rojo tiene su botón.

| Síntoma | Causa probable | Qué hacer |
|---|---|---|
| Por cable, la pantalla del coche se queda congelada y «Desconectar» y «Conectar» no lo arreglan | La app de espejo del coche (QDLink) se ha colgado con el cable puesto: deja de contestar y ni lee lo que le llega. Lo hace el coche, no el móvil. | Desenchufa el cable, vuelve a enchufarlo y abre QDLink en la pantalla del coche; Qonecta+ reconecta sola. Te lo dice por voz y con un aviso en el móvil («La app del coche se ha colgado»). Si ya hubo imagen en el viaje y el Bluetooth del coche sigue conectado, no hace falta: Qonecta+ sigue sola por Wi-Fi Direct («Pasar a Wi-Fi Direct si el cable se cae», de serie). |
| El coche no aparece («Buscando…» todo el rato) | El coche no está en la zona Wi-Fi del móvil, la zona Wi-Fi se apagó sola, o la app de espejo no está abierta en el coche. Con Wi-Fi Direct: la zona Wi-Fi encendida o el Wi-Fi apagado. | Mira la fila «Red»: debe decir «Zona Wi-Fi activa (…)». Une el coche a la zona Wi-Fi (Ajustes › Wi-Fi del coche) y abre la app de espejo. Quita el apagado automático de la zona Wi-Fi. A los 5 minutos sin anuncios del coche Qonecta+ se para: pulsa «Conectar» otra vez. |
| «El puerto 18463 está ocupado (¿QDLink abierto?)», o «Puerto 18463 · Ocupado» en la «Comprobación» | La app QDLink (u otra) está abierta en el móvil y ocupa el puerto. | «Forzar detención» de QDLink. Qonecta+ lo reintenta cada 5 s y el aviso desaparece solo. |
| Pantalla negra en el coche, o la fila «Auto» con un error | Android Auto no arrancó: el móvil estaba bloqueado («No arranca: desbloquea el móvil»), falta el modo desarrollador o la accesibilidad. | Desbloquea el móvil (con el aviso «Desbloquea el móvil para iniciar Android Auto», arranca solo al desbloquear). Si sigue, revisa la «Comprobación» y pulsa «Desconectar» y «Conectar». Para saber qué falla, activa Diagnóstico › «Prueba sin Android Auto (patrón)»: si ves la imagen de prueba, la conexión va bien y el problema es Android Auto (apágala después). Si nada funciona, prueba el motor «Original de headqlink». |
| La imagen va a tirones o con retraso | Zona Wi-Fi en 2,4 GHz, coche lejos del móvil, móvil caliente, perfil demasiado alto o pantalla del móvil encendida (con ella Android busca redes Wi-Fi a menudo). | Zona Wi-Fi en 5 GHz, perfil «Automático» o «Coche» (se adaptan solos al enlace: en el log, líneas `enlace: congestión…`), bloquea el móvil y enfríalo. Si sigue, prueba «Medio». |
| Muchos cortes de radio (la imagen se para medio segundo una y otra vez; en el log, líneas «Corte … RADIO» y «enlace muy congestionado») | La radio entre el móvil y el coche no da más: zona Wi-Fi en 2,4 GHz, el móvil en un bolsillo, en una bandeja metálica o lejos de la pantalla. Qonecta+ ya baja la calidad todo lo que puede (hasta 1,2 Mbit/s y 20 fps), pero con la radio saturada no basta. | Pon la zona Wi-Fi en **5 GHz** (Ajustes › Zona Wi-Fi › Banda). Saca el móvil de bolsillos y bandejas metálicas y déjalo cerca de la pantalla del coche. Lo más estable es el **cable USB**. En el log, la línea «radio de la zona Wi-Fi» dice la banda y el canal cuando Android deja leerlos. |
| La imagen va menos fluida que con el HeadQLink original | El original enviaba 60 fps; Qonecta+ envía 30 (lo que pide el coche) para que el móvil no se caliente. O el móvil ya está caliente y la adaptación térmica ha bajado los fps, o el enlace va justo y se han bajado el bitrate o los fps. | «Ajustes de imagen» › «Fluidez» › «60 fps · máxima fluidez» (con el perfil «Coche» o «Automático»). Si el calor baja los fps, «Protección térmica» › «Suave» (sección 6). En el log, las líneas «HQL/Térmico» («estado térmico 2» o más) y «enlace:» dicen cuál de las dos cosas pasa. |
| La imagen se congela unos 10 s y luego se reconecta | En versiones anteriores, un fotograma completo de más de ~512 KB colgaba el receptor del coche, que dejaba de leer hasta que se cortaba la conexión. **Corregido**: Qonecta+ ya no envía ninguno tan grande y los mantiene en unos 300 KB como mucho. | Actualiza Qonecta+. Si te pasa con el perfil «Básico» (ahí el tamaño lo decide Android Auto), usa «Automático» o «Coche». Si sigue, exporta el log (sección 8). |
| Un vídeo o un canal de TV se ve sin sonido | Su audio es AC-3, E-AC-3 (Dolby Digital Plus) o DTS, que muchos móviles no saben decodificar. **Corregido**: Qonecta+ lo decodifica con FFmpeg cuando el móvil no puede. | Actualiza Qonecta+. Si aún sale «Sin sonido: este móvil no puede decodificar el audio…», exporta el log (sección 8). |
| Se desconecta a menudo | Apagado automático de la zona Wi-Fi, ahorro de batería, QDLink abierta o la app de espejo del coche cerrada. | Los cortes cortos se reconectan solos («Reconectando…»). Si son largos o frecuentes: «Batería sin restricciones», «Samsung: apps que nunca se suspenden», quita el apagado automático y cierra QDLink. Si sigue, exporta el log (sección 8). |
| Notificación «Arranca (o vuelve a arrancar) el servidor de Android Auto», o la fila «Auto» dice «Esperando al servidor de Android Auto» | Arranque manual y Android Auto no atiende: su servidor está apagado (tras reiniciar el móvil o actualizar Android Auto) o bloqueado: una conexión se cortó a medias (algo se conectó y se fue sin decir nada, o una sesión se cortó de golpe). | Toca la notificación o la fila: Android Auto › ⋮ › «Parar servidor» (si aparece) y ⋮ › «Iniciar servidor de la unidad principal». Qonecta+ lo reintenta cada 5 s y sigue solo. |
| Notificación «Qonecta+ no encuentra el botón del servidor» | Android Auto se ha actualizado y ha cambiado su menú ⋮ (la automatización lo busca por su texto). | «Abrir AA» y arráncalo a mano, o «Arranque manual». Mira [Versiones de Android Auto](#versiones-de-android-auto) y exporta el log (sección 8). |
| Notificación «Android Auto se conecta y se corta a los pocos segundos» | Síntoma conocido de algunas versiones nuevas de Android Auto (17.8). | Borra la caché de Android Auto (Ajustes › Aplicaciones › Android Auto › Almacenamiento › Borrar caché), para e inicia su servidor, o vuelve a una versión probada ([Versiones de Android Auto](#versiones-de-android-auto)). |
| La accesibilidad se desactiva sola | Android la desactiva al actualizar la app, o si la app se cerró de golpe. Algunos fabricantes también. | «Comprobación» › «Activar». Si dice «Activada pero sin funcionar», apágala y enciéndela. Si dice «Ajuste restringido», «Permitir ajustes restringidos» (sección 3). Quita las restricciones de batería. |
| Android Auto pide en el coche que mires el móvil | Es la primera vez que Android Auto ve esta «pantalla de coche», o tiene que pedirte un permiso o una confirmación. | Aparca, desbloquea el móvil y acepta lo que pida Android Auto. Normalmente solo pasa una vez. |
| El móvil se calienta mucho | Perfil «Muy alto» o «Alto», sol directo, pantalla encendida, carga inalámbrica. | Sección 6. |
| Notificación «Servidor de Android Auto abierto · Desbloquea el móvil para cerrarlo» | La sesión terminó con el móvil bloqueado y el servidor de Android Auto sigue abierto. | Desbloquea el móvil: Qonecta+ lo cierra. |
| Tras una parada tarda mucho en volver, o hay que cerrar y abrir la app | La parada duró más que «Esperar al coche» y Qonecta+ lo cerró todo; al desbloquear, primero cierra Android Auto («Cerrando Auto…») y después hay que arrancarlo otra vez. | Sube «Esperar al coche» a «15 min» (Ajustes de imagen › Avanzado) y activa la conexión automática por Bluetooth: al volver, Android Auto sale al instante sin desbloquear. Si ves «Desbloquea el móvil para iniciar Android Auto», desbloquéalo y espera: arranca solo, sin abrir la app. |
| «Cerrando Auto…» o «Arrancando Auto…» no se quita, o la notificación «El servidor de Android Auto sigue encendido · Tocar para apagarlo» | La automatización de los ajustes de Android Auto no terminó (por ejemplo, el móvil se bloqueó a mitad). | La capa se quita sola a los 15 s. Toca la notificación con el móvil desbloqueado para apagar el servidor. Si se repite, exporta el log (sección 8): las líneas «ciclo:» cuentan cada paso. |
| Los datos del coche se congelan al bloquear el móvil (velocidad, ruta, viaje, consumo; vuelven al desbloquear) | La ubicación de Qonecta+ es solo «mientras se usa la app» y Android le corta el GPS con el móvil bloqueado. La pantalla del coche y los sensores de movimiento siguen; el GPS no. | «Comprobación» › «Ubicación todo el tiempo» › «Abrir» › «Permitir todo el tiempo». En el log, «GPS: ubicación todo el tiempo sí · con el móvil bloqueado llega» confirma que ya va. |
| La conexión automática no arranca | El nombre Bluetooth no coincide, o Android no la deja arrancar en segundo plano. | Revisa el texto del aviso «Conexión automática», quita las restricciones de batería o toca la notificación «Toca para conectar Qonecta+». |
| No se instala o no se actualiza | Play Protect, Bloqueador automático de Samsung o una versión con otra firma. | Sección 2. |

---

## 8. Exportar el log para pedir ayuda

Si algo falla, el log ayuda mucho a encontrar la causa. **Expórtalo justo después del problema**, y si puedes apunta la
hora a la que pasó.

1. Menú ⚙ › «Diagnóstico».
2. Pulsa **«Exportar log»**. Verás «Exportando el log…» y después «Guardado en Descargas/Qonecta/…».
3. Se abre «Compartir log de Qonecta+»: envíalo por correo, Telegram, Drive o la app que quieras, o déjalo guardado.

<!-- captura: pantalla Diagnóstico con «Exportar log» -->

**Dónde queda:** `Descargas/Qonecta/Qonecta-log-AAAAMMDD-HHMMSS.zip`. En Android 9 o anterior queda en la carpeta
de la app (`Android/data/com.headqlink.app/files/exports/`) y el aviso dice la ruta exacta.

**Qué lleva el ZIP**

| Archivo | Contenido |
|---|---|
| `resumen.txt` | Versión de la app, modelo de móvil y versión de Android, tus ajustes, conexión y motor, estado actual, interfaces de red, últimas sesiones y la lista de archivos incluidos. |
| `logs/` | El registro completo, con `sessions.csv` (una línea por sesión con el coche). |
| `car/`, `perf/`, `logcat/`, `crash/` | Diario del coche, rendimiento, log del sistema de la app y cierres inesperados (los más recientes). |

**Privacidad del log**

- **Sí lleva:** identificadores del coche (CarUUID, ProjectID), direcciones IP, nombres de red, modelo del móvil y tus
  ajustes.
- **No lleva:** tus viajes con GPS (`trips/` nunca se exporta), coordenadas ni destinos, ni capturas de pantalla. Los
  logs de versiones anteriores sí podían llevar alguna ubicación.
- **No se envía nada solo:** tú eliges con quién lo compartes. Mejor por privado, sin publicarlo abierto.

Puedes pedir ayuda en la página del proyecto en GitHub: [CharlysEV/qonecta](https://github.com/CharlysEV/qonecta).

---

## 9. Seguridad, privacidad y aviso legal

### Permisos y para qué se usan

| Permiso | Para qué | Cuándo |
|---|---|---|
| Accesibilidad «Qonecta+ táctil» | Arrancar y parar el servidor de Android Auto pulsando su menú de desarrollador, y recibir los toques del coche. **Está limitada a Android Auto:** no ve otras apps. | Android Auto 17.4 o superior |
| Dispositivos Wi-Fi cercanos (o Ubicación en Android 12 o anterior) | Unirse a la red Wi-Fi Direct del coche. | Solo con «Wi-Fi Direct» |
| Notificaciones | Ver el estado de la conexión y los avisos. | Siempre (recomendado) |
| Bluetooth (dispositivos cercanos) | Reconocer el Bluetooth del coche. | Solo con la conexión automática |
| Batería sin restricciones | Seguir funcionando con la pantalla apagada. | Recomendado |
| Mostrar sobre otras apps | Abrir Android Auto con el móvil en segundo plano. | Opcional |
| Fotos, vídeos, música y ubicación | Galería, tu música y paneles de conducción. | Opcional, «Auto extendido» |
| Ubicación todo el tiempo | Que los paneles de «Coche» sigan con el móvil bloqueado. Solo se usa con el enlace en marcha o las pantallas «Coche» abiertas. | Recomendado, «Auto extendido» |
| Micrófono | «Hablar» en «Buscar destino»: lo entiende el reconocimiento de voz del móvil. | Opcional, «Auto extendido» |
| Internet | Servicios de «Auto extendido» (OpenStreetMap, OSRM, Open-Meteo, radio-browser.info), el buscador de destinos (Photon y el de direcciones de Android, de Google: reciben lo que escribes), el mapa de los viajes (teselas de OpenStreetMap), tus listas de TV y radio y, si la configuras, la nube de Leapmotor (datos reales del coche, solo lectura). | Solo esas funciones |

- Qonecta+ **no envía telemetría** ni tiene anuncios.
- **No comparte el GPS** con Android Auto por defecto.
- Sus servicios internos no están abiertos a otras apps.
- El APK declara otros permisos heredados de Open Headunit. Qonecta+ no los pide durante la configuración; el
  micrófono solo se usa para «Hablar» en el buscador (si no está permitido, el coche dice cómo darlo).
- Los **destinos recientes** del buscador y los **recorridos de los viajes** se guardan solo en el móvil (el log no
  lleva ni destinos ni posiciones).

> [!IMPORTANT]
> **El servidor de Android Auto.** Con Android Auto 17.4 o superior, Qonecta+ enciende el «servidor de unidad
> principal» del modo desarrollador de Android Auto. Mientras está encendido, escucha en todas las redes del móvil, así
> que **Qonecta+ lo apaga al terminar**: al pulsar «Desconectar» o cuando vence «Esperar al coche» (como mucho 15
> minutos sin coche, con Android Auto en pausa y ocupando el servidor). Con el móvil bloqueado no puede apagarlo, y lo
> deja en espera hasta que lo desbloquees («Auto en espera hasta que desbloquees el móvil…»). **Desbloquea el móvil
> después de cada viaje.**
>
> Con el arranque manual (sin accesibilidad), Qonecta+ no puede apagarlo: al terminar cierra Android Auto, pero el
> servidor sigue encendido (es lo que deja empezar el próximo viaje sin tocar nada). **Páralo tú** (Android Auto › ⋮ ›
> «Parar servidor unidad principal») si no lo vas a usar, sobre todo en una Wi-Fi pública.

**Cuando no la uses:**

- Pulsa «Desconectar» si abriste Qonecta+ fuera del coche: empieza a conectar sola al abrirse.
- Apaga la zona Wi-Fi.
- Desactiva «Conectar al detectar el Bluetooth del coche» si no quieres que arranque sola.
- Si dejas de usarla una temporada, apaga la accesibilidad «Qonecta+ táctil» y, si quieres, sal del modo desarrollador
  de Android Auto.

### Aviso legal

- **El software se ofrece «TAL CUAL», SIN GARANTÍAS de ningún tipo.** Es experimental, usa un protocolo no documentado y
  puede fallar o dejar de funcionar en cualquier momento.
- **Los autores no se hacen responsables** de daños de ningún tipo: accidentes, lesiones, daños al coche, al móvil o a
  terceros, pérdida de datos, multas, pérdida de garantías o incumplimiento de condiciones de terceros. Lo usas **bajo
  tu propia responsabilidad**.
- **No lo uses mientras conduces.** El conductor es el único responsable de cumplir las normas de tráfico. No veas
  vídeos, TV, webs ni juegos en marcha.
- Qonecta+ **no está afiliado, respaldado ni patrocinado** por Leapmotor, Google, Neusoft, Open Headunit ni ninguna
  otra empresa o proyecto. Leapmotor, C10, Android Auto y QDLink son marcas de sus respectivos dueños.

### Licencia y créditos

- **Qonecta+ es de [CharlysEV](https://github.com/CharlysEV)** (Copyright © 2026 CharlysEV).
- Licencia **[GNU AGPL-3.0](LICENSE)**. Tienes derecho a obtener el código fuente: está en
  [github.com/CharlysEV/qonecta](https://github.com/CharlysEV/qonecta). Las secciones 15 y 16 de la licencia (sin
  garantía y limitación de responsabilidad) también se aplican.
- Basado en **[headqlink](https://github.com/ryazrm/headqlink)** de **ryazrm**, que a su vez parte de
  **[Open Headunit](https://github.com/andreknieriem/open-headunit)** de **André Rinas (andreknieriem)**, y del trabajo
  original de **Michael Reid** ([aviso de copyright](COPYRIGHT_MICHAEL_REID_GPLv3AFFERO.txt)). Qonecta+ es un proyecto
  independiente, sin relación con HeadQLink, Open Headunit ni sus autores.
- Motor de protocolo **QDAuto**: [CharlysEV/qdauto](https://github.com/CharlysEV/qdauto).
- Datos reales del coche (cuenta Leapmotor): el protocolo, portado de **[LMB10](https://github.com/txurtxil/LPB10)**, de
  **txurtxil** (GPL-3.0); las órdenes del widget «Coche» y el consumo semanal, según
  **[leapmotor-api](https://github.com/markoceri/leapmotor-api)**, de **markoceri**; el depósito del REEV y el historial
  de viajes, según **[leapmotor-mate](https://github.com/ProtossBlaster/leapmotor-mate)**, de **ProtossBlaster** (las
  dos, AGPL-3.0).
- Coche 3D: **[three.js](https://threejs.org)** (MIT) y el modelo «LEAPMOTORS C10», de **vinishows-1753d1** (CC BY
  4.0, modificado). Mapas: **[Leaflet](https://leafletjs.com)** (BSD 2-Clause).
- Datos en línea: mapas, carreteras y cargadores © colaboradores de **OpenStreetMap** (ODbL), con Overpass, OSRM,
  Photon (komoot) y Nominatim; tiempo y altitud de **Open-Meteo.com** (CC BY 4.0) y Open Topo Data; cargadores en
  España del registro del MITECO publicado por la DGT y en Alemania del Ladesäulenregister de la
  **Bundesnetzagentur** (CC BY 4.0) y en Suiza de la **Oficina Federal de Energía** (ich-tanke-strom.ch, datos abiertos); radio de **radio-browser.info**; lugares de la Guía del camino de **Wikipedia**
  (CC BY-SA); letras del Karaoke de **LRCLIB**.
- Emuladores: Nestopia, halfNES, bsnes, ClownMDEmu y PCSX ReARMed, cada uno con su licencia. Todo, en
  [NOTICE](NOTICE).
