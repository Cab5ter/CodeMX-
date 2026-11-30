# CodeMx móvil · Hito 2

[Rúbrica del Hito 2](https://proyecto-integrador-font-mobile-26-3.netlify.app/#hito-2) · [Entrega en Teams](https://proyecto-integrador-font-mobile-26-3.netlify.app/#entregar)

La adaptación usa los retos de programación de CodeMx como catálogo. Cada reto
conserva título y enunciado. La dificultad cumple la función de categoría y
determina los puntos al resolverlo. La disponibilidad del catálogo se muestra
como cantidad de retos que coinciden con la búsqueda. Los conceptos comerciales
de precio y stock se sustituyen por estos datos educativos.

## Preparar Spring Boot y PostgreSQL

Usa el backend `backend-java` de CodeMx con Java 25 o posterior y PostgreSQL.
Mantén configurados `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` y
`CODEMX_FIREBASE_PROJECT_ID` como en el Hito 1. Ejecuta `mvn spring-boot:run` desde
`backend-java` para iniciar en el puerto 8080. Hibernate agrega la columna
`retos.retos.image_url` a una base existente y el servidor la expone como
`imageUrl`. Los retos base se cargan en instalaciones nuevas. Reiniciar
con una base existente conserva títulos, imágenes, casos de prueba y cursos.

| Operación | Ruta | Resultado |
| --- | --- | --- |
| Listar | `GET /api/retos` | Catálogo con `imageUrl` y permiso de edición |
| Consultar | `GET /api/retos/{id}` | Un reto y sus datos de catálogo |
| Crear | `POST /api/retos` | Nuevo reto y su identificador |
| Actualizar | `PUT /api/retos/{id}` | Cambios en título, enunciado, dificultad y portada |
| Eliminar | `DELETE /api/retos/{id}` | Eliminación con confirmación en Flutter |

Cada cuenta autenticada puede crear retos y gestionar los que creó. Para editar
los retos base durante la demostración, consulta `GET /auth/yo` con la sesión
de CodeMx y añade el `id` a `CODEMX_CATALOGO_ADMIN_IDS` al iniciar Spring.
Varios identificadores se escriben separados por comas. Los retos asociados con
una lección se conservan y la API devuelve 409 al intentar eliminarlos.
El formulario del Hito 2 administra el catálogo. Los casos de prueba que
permiten calificar un reto se administran por separado.

## Publicar portadas en Supabase

1. En el proyecto de Supabase que se usará para la entrega, crea un bucket
   público llamado `productos`.
2. Sube los tres WebP desde `assets` del proyecto Flutter, respetando los nombres
   `reto-basico.webp`, `reto-intermedio.webp` y `reto-avanzado.webp`.
3. Con Spring ya iniciado al menos una vez, guarda las URLs con el script desde
   la raíz de CodeMx. El script llena portadas ausentes de retos sin autor de
   catálogo y conserva las URLs que ya se asignaron.

   ```sh
   psql -d codemx_spring \
     -v supabase_url=https://TU_PROYECTO.supabase.co \
     -f scripts/asignar-portadas-hito2.sql
   ```

4. Abre una URL pública y el catálogo en Android. Flutter carga el valor de
   `imageUrl` con `Image.network`. Si falta la URL o falla la imagen, muestra la
   portada local del nivel. El formulario permite asignar una URL HTTPS a
   cualquier reto editable.
5. Captura el bucket en el panel de Supabase con las tres imágenes visibles.

Las portadas se generaron con ImageGen. Se usa una por nivel y cada reto puede
tener su propia URL. [Documentación de Supabase Storage](https://supabase.com/docs/guides/storage/buckets/fundamentals)

<details>
<summary>Prompts de las portadas</summary>

- `reto-basico.webp` · Create one single finished 3:2 landscape cover artwork for CodeMx, a Spanish coding education mobile app. Ink navy background with a large centered emerald/cyan dimensional terminal prompt made of translucent glass, a few geometric circuitry etchings and subtle grid, elegant high-contrast polished technical editorial illustration with luminous mint edge lighting, clean and sparse, no readable text, no logos, no watermarks. Visual remains recognizable in a small landscape mobile card cropped moderately at top and bottom.
- `reto-intermedio.webp` · One single landscape 3:2 CodeMx educational app cover, polished technical editorial illustration of translucent cyan and blue logic-flow modules, four large glass nodes connected via right-angle strokes in a clear branching circuit, centered with plenty of dark ink navy subtle grid margins, precise modern luminous edge lighting, distinct from a computer terminal, no typography, no logos, no watermark. Readable at small mobile card size.
- `reto-avanzado.webp` · One finished landscape 3:2 CodeMx educational app cover: dimensional glass algorithm graph tree with large spherical nodes on the ends of straight branches in bright apricot and muted violet, atop a fine engineering grid, dark ink navy backdrop. Center achievement in the middle horizontal band for a cropped mobile card. Restrained technical editorial illustration, no typography or logos or watermarks.

</details>

## Configurar Google en Firebase para Android

1. En el mismo proyecto Firebase que usa Flutter, habilita
   **Authentication → Sign-in method → Google** y selecciona el correo de
   asistencia del proyecto.
2. En la app Android con identificador `com.example.login_rive_animation`,
   registra el SHA-1 de la firma del APK. En la carpeta `android` ejecuta
   `./gradlew signingReport` y toma la huella de la variante que instalarás.
3. Descarga `google-services.json` para esa app. De su sección `oauth_client`
   toma el `client_id` de tipo 3 (cliente OAuth web). Flutter lo recibe como
   `GOOGLE_SERVER_CLIENT_ID`. El JSON se mantiene local.
4. Desde Flutter, inicia en el emulador con el siguiente comando.

   ```sh
   flutter pub get
   flutter run -d emulator-5554 --dart-define=GOOGLE_SERVER_CLIENT_ID=TU_CLIENTE_WEB
   ```

El emulador Android conecta a `10.0.2.2:8080`. En un teléfono con la misma red
Wi-Fi que el backend, agrega `--dart-define=CODEMX_API_BASE_URL=http://IP_LAN:8080`.
Para iOS, registra el identificador de la app en Firebase para iOS, pasa el
`CLIENT_ID` como `GOOGLE_IOS_CLIENT_ID` y asigna su `REVERSED_CLIENT_ID` en
`ios/Flutter/GoogleSignIn.local.xcconfig` con
`GOOGLE_IOS_REVERSED_CLIENT_ID = TU_ESQUEMA_INVERSO`. Configura también las
opciones Firebase de iOS en el archivo local de la app.

Google obtiene un ID token de Google, Firebase lo intercambia por una sesión,
y Flutter manda el ID token de Firebase a `POST /auth/firebase`. Spring valida
ese token y devuelve el JWT de CodeMx. El osito celebra al completar ambos
pasos. Configuración lee correo, UID, foto y fecha de creación de Firebase
y cierra las sesiones de Firebase y de CodeMx.
[Documentación de Firebase](https://firebase.google.com/docs/auth/flutter/federated-auth) · [Paquete google_sign_in](https://pub.dev/packages/google_sign_in)

## Pruebas

Desde Flutter, ejecuta `flutter analyze`, `flutter test` y
`flutter build apk --debug`. El test de widgets verifica el flujo de Google
con un doble de Firebase, el reintento del catálogo y la combinación de
búsqueda y filtro.

La prueba Android `integration_test/hito2_catalog_test.dart` usa una cuenta
existente. Guarda `TEST_EMAIL` y `TEST_PASSWORD` en un JSON privado y ejecuta:

```sh
flutter drive --driver=test_driver/integration_test.dart \
  --target=integration_test/hito2_catalog_test.dart -d emulator-5554 \
  --dart-define-from-file=/ruta/privada/hito2.json
```

Con `TEST_USE_LOCAL_LOGIN: "true"`, el test usa una cuenta de la API de
CodeMx en el backend local. Esta modalidad permite comprobar el catálogo y sus
cambios en PostgreSQL antes de configurar Google en Firebase. Para verificar
Google, usa el botón del login con una cuenta de prueba en el dispositivo.

## Guion de evidencia en Android

1. Abre **Continuar con Google**, elige la cuenta y muestra la animación.
2. Muestra las portadas del catálogo, los puntos y la dificultad. Busca
   `area` y selecciona **Básico** para encontrar **Área del cuadrado**.
3. Crea un reto con título, enunciado, nivel y una URL pública del bucket.
   Encuéntralo por título, edítalo y después elimínalo confirmando el diálogo.
4. Con la sesión abierta, deja la API temporalmente fuera de servicio e intenta
   recargar el catálogo. Muestra **Servidor no disponible**, restablece la API
   y pulsa **Reintentar**.
5. Abre **Configuración**, muestra el gafete de una cuenta de demostración y
   cierra sesión. Usa un emulador o teléfono Android durante toda la grabación.

La rúbrica pide el video, captura del bucket y los enlaces a
[Flutter](https://github.com/Cab5ter/login_rive_animation) y
[Spring Boot](https://github.com/Cab5ter/CodeMX-/tree/SpringBoot).
También exige cuatro commits adicionales del Hito 2 en tres fechas distintas
después de la entrega del Hito 1. Las fechas deben corresponder a trabajo real.
Las fechas de autor del 26 al 30 de noviembre agrupan los cambios por tema.
Los commits de esta publicación se crearon el 30 de noviembre.

## Verificación disponible

- Pasaron 25 pruebas de Flutter y 11 de Spring. El análisis de Flutter terminó
  sin incidencias y se compiló el APK Android.
- En PostgreSQL temporal se verificaron las cuatro operaciones, la
  persistencia de `imageUrl`, la conservación de un reto editado tras reiniciar
  Spring y el rechazo de cambios sin autorización. También se comprobó que la
  actualización conserva el caso de prueba y que la API protege los retos
  vinculados a lecciones.
- En el emulador Android pasó el recorrido de búsqueda, filtro, alta,
  edición, baja, apertura de Configuración y cierre de la sesión local.
- El [video local](evidencias/hito2/codemx-hito2-demo-local-android.mp4) muestra la
  búsqueda, el filtro, el alta, la edición y la baja en un emulador Android con
  Spring y PostgreSQL locales. La sesión del video es de prueba de CodeMx.
- El acceso a las consolas de Supabase y Firebase estuvo bloqueado durante la
  sesión. Quedan pendientes la publicación y captura del bucket, la prueba
  real de Google y el video completo para Teams.
