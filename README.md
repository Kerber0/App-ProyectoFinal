# Grupo Dorna — Android

Aplicación Kotlin y Compose para consultar información del Grupo Dorna a través
de su API REST. La arquitectura local y las suites JVM están verificadas; la
preparación productiva sigue condicionada por el backend, la identidad, la firma
y las validaciones de destino descritas en
[Limitaciones conocidas](docs/LIMITACIONES.md).

## Arquitectura

Un único módulo `:app`, con separación por paquetes bajo `com.example.grupodorna`:

```text
MainActivity.kt          Entrada Android: edge-to-edge y setContent
DornaApplication.kt      Inicialización de Hilt
ui/
  DornaApp.kt            Tema y observación de sesión con Lifecycle
  splash/               Comprobación inicial de sesión
  auth/                 Formulario, AuthViewModel y estado de autenticación
  dashboard/            Resumen y filtros por contexto autorizado
  ModulePlaceholderScreen.kt  Destinos sin integración disponible
core/
  ui/theme/             Tema, colores y tipografía compartidos
  ui/components/        TopBar, tarjetas, búsqueda, filtros y estados de consulta
data/                   Implementaciones de repositorios y fuentes de datos
domain/                 Modelos y contratos de repositorios del negocio
di/                     Módulos Hilt que conectan contratos e implementaciones
navigation/             Grafo y rutas de Navigation Compose
```

`domain` define `SessionStateProvider` y `SessionTokenStore`; `SessionManager`
y el almacén Keystore se enlazan mediante Hilt. `navigation` contiene
el grafo, catálogo de destinos y ViewModel. Los módulos empresariales disponibles
consultan repositorios según contratos locales; las secciones no cubiertas
comunican su integración pendiente.

## Navegación y contexto

`AppNavigationViewModel` expone CHECKING, SIGNED_OUT o SIGNED_IN. Splash espera
el resultado, después abre Login o Dashboard y limpia el historial de acceso.
Un cambio a SIGNED_OUT elimina las pantallas privadas; su contenido no se
renderiza sin sesión y permiso efectivo. Cambiar usuario/empresa retira el
contexto anterior y descarta respuestas tardías.

`SessionManager` empieza en SIGNED_OUT. Los tokens guardados son candidatos
para validación, nunca una sesión autenticada por sí solos. El shell muestra
solo destinos permitidos por la empresa autorizada; los roles son informativos.
Dashboard y módulos usan estado del propietario y repositorios. Las rutas sin
argumentos se centralizan en `AppDestination`.

## Reglas de dependencia

- `ui` agrupa pantallas, ViewModel y estados por funcionalidad. Los Composable
  renderizan estado y envían eventos; no acceden a Retrofit, DAO ni DataStore.
- Los ViewModel dependen de contratos de `domain`. Un caso de uso se incorpora
  solo cuando coordina lógica que lo justifique; no es una capa obligatoria.
- `domain` contiene Kotlin independiente de Android, Compose, Retrofit, Room
  y Hilt. No depende de `data` ni de `ui`.
- `data` implementa los contratos de `domain` y decide entre fuentes remotas
  y locales. Se organiza en `remote/{api,dto,mapper,interceptor}`,
  `local/{database,dao,entity,mapper}` y `repository` cuando sean necesarios.
- DTO, modelos de dominio, entidades Room y estados de UI tienen propósitos
  distintos. Los mappers pertenecen a la capa que conoce la representación
  externa; no se propagan objetos Retrofit o Room a la UI.
- `di` enlaza implementaciones con contratos mediante Hilt. `navigation`
  coordina destinos y argumentos; no contiene lógica de negocio.
- `core` aloja piezas compartidas con uso real. No se crean BaseViewModel,
  BaseRepository, contenedores de resultados o gestores globales por anticipado.

Flujo previsto: Compose → ViewModel → caso de uso opcional → contrato de
repositorio → implementación en `data` → API/Room. El contenedor Hilt resuelve
las dependencias. La organización se mantiene en un módulo hasta que exista
una razón concreta para dividirlo.

## Sistema visual

Material 3 con azul petróleo y superficies neutras, modos claro/oscuro según el
sistema y sin colores dinámicos. `core/ui/theme` define colores, tipografía,
formas y dimensiones compartidas; los recursos XML ajustan el fondo de arranque.

`core/ui/components` contiene `DornaTopBar`, `DornaContent`, `DornaCard`,
`DornaSectionHeader`, búsqueda, filtros y estados de carga/vacío/error.
Los componentes reciben estado y callbacks; no consultan repositorios.
`DornaUiSemantics` proyecta estados de carga, vacío, error, offline y sesión,
sin convertirse en fuente de autorización o duplicar el estado del propietario.

`DornaContent` centra el contenido con ancho máximo de 1040 dp y márgenes de
16/24 dp según el espacio disponible. El contenedor de filtros permite saltos
de línea. Los textos no tienen alturas fijas; los placeholders son desplazables.
La navegación cambia entre barra y rail; los módulos preparados usan dos paneles
según ancho/fuente disponibles, conservando contexto y autorización.

Las previews de `DornaApp.kt` y `DornaComponentsPreview.kt` incluyen teléfono,
tablet, modo oscuro y fuente al 200 %. La galería solo aparece en previews,
sin datos empresariales ficticios ni ruta accesible desde la aplicación.
Hay pruebas JVM de contraste y pruebas instrumentadas de búsqueda, selección
y reintento; consultar el estado para distinguir lo compilado de lo ejecutado.

## API y alcance

El contrato local `docs/api/openapi_dorna_api5.json` (Dorna API DEMO
0.20.5-candidato) respalda las operaciones integradas; roles propios usa además
el acuerdo explícito con el servidor. No se ha validado el servidor empresarial.
Las carencias vigentes y su procedencia se resumen en
[Limitaciones conocidas](docs/LIMITACIONES.md). Las implementaciones fake quedan en
debug/pruebas; release comunica integración pendiente y no recurre a ellas.

La fuente canónica reside en el repositorio API, en
`src/main/resources/static/api/v1/openapi.json`. Android mantiene esta copia
porque se publicará en un repositorio independiente. Ambas copias documentales
deben ser idénticas al canónico y sincronizarse con cada cambio. La copia actual
tiene SHA-256
`F22D6F2D2CB83D743642FAAE6ABE852D26E521246AC3D7C05E67070EE04AE99C`;
puede comprobarse de forma portátil con `sha256sum docs/api/openapi_dorna_api5.json`
o el equivalente SHA-256 del sistema local.

La aplicación es de consulta. La escritura prevista se limita a observaciones
de obras autorizadas, únicamente online. No conecta directamente a PostgreSQL.
Los tokens se guardan cifrados; Room conserva solo una copia mínima protegida
de Clientes con autorización/caducidad, no login offline. La actualización es
en proceso y manual/controlada, sin cola de modificaciones offline.

## Compilación y pruebas

Requisitos: JDK 21, Android SDK 36.1 y `local.properties` con el SDK local.
Versiones y dependencias en `gradle/libs.versions.toml`. Kotlin integrado en
AGP, KSP para Hilt/Room y Kotlin Serialization para JSON.

Desde PowerShell, si Java no está configurado en la terminal:

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr'
./gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest --console=plain
```

`gradle.properties` usa `file.encoding=COMPAT` para evitar el fallo del archivo
de argumentos de Java en Windows con rutas de usuario no ASCII. Los fuentes
permanecen en UTF-8.

Los tests JVM residen en `app/src/test`; incluyen una prueba del stack
Retrofit/OkHttp/JSON/corrutinas mediante MockWebServer. Su endpoint `fixture`
es exclusivo del test y no representa la API Dorna. Las pruebas instrumentadas
están en `app/src/androidTest` y requieren un dispositivo o emulador:

```powershell
./gradlew.bat :app:connectedDebugAndroidTest --console=plain
```

## Red

`NetworkModule` proporciona OkHttp, JSON y `ApiService`. Este último crea
contratos Retrofit y ejecuta sus llamadas con `ApiResult`; no define endpoints
Dorna. Los repositorios mapean DTO a dominio y los errores al estado UI.
No se invoca desde Composable. Al arrancar se valida la sesión guardada.

Las propiedades Gradle `DORNA_API_BASE_URL_DEBUG` y `DORNA_API_BASE_URL_RELEASE`
configuran `BuildConfig.API_BASE_URL` por variante. Permanecen vacías hasta conocer
el entorno real. Se pueden definir en el archivo
Gradle personal del usuario (fuera del repositorio) o mediante `-P` al compilar.
Release exige HTTPS. Debug admite además HTTP solo para `10.0.2.2`, `localhost`
y `127.0.0.1`. La URL debe terminar en `/api/v1/` y no incluir usuario, contraseña, query ni
fragmento. Es configuración de servidor, nunca un lugar para credenciales.
Sin configuración válida las llamadas devuelven NOT_CONFIGURED sin salir a red.

Timeouts: conexión 15 s, lectura/escritura 30 s, llamada total 60 s. Sin retries
automáticos ni redirects. Accept JSON por defecto, respetando los encabezados
explícitos de cada contrato, por ejemplo para descargar documentos.
TLS conserva la validación normal de certificado y hostname; HTTP está bloqueado
por el manifest de release. Debug limita HTTP local mediante configuración de
seguridad de red y validación de URL. Los certificados locales confiados existen solo en los tests.

`ApiResult` distingue Success, NoContent (204/205) y Failure. Los cuerpos de
error no se trasladan a UI. `NetworkErrorMapper`
clasifica HTTP, conexión, timeout, TLS y parsing; propaga la cancelación.
`NetworkError.messageRes()` da mensajes de usuario sin excepciones técnicas.
Autenticación usa el contrato `docs/api/openapi_dorna_api5.json`: `AuthApi` define
login, refresh, logout y me. `RemoteAuthRepository` coordina validación, persistencia,
renovación y cierre. `SessionInterceptor` añade Bearer solo al origen configurado,
renueva una vez ante 401 y no renueva ante 403. El cliente de autenticación está
separado para evitar ciclos y bloqueos al renovar. Se respeta Retry-After en auth.

Debug instala diagnósticos limitados a método, estado y duración, sin URL,
cabeceras, cuerpos ni mensajes de excepción. Release no instala ese interceptor.
Se retiró la dependencia de logging genérica, ya innecesaria.

Los tests HTTPS emplean MockWebServer y okhttp-tls, este último solo en JVM tests.
AGP habilita pruebas para ambos build types mediante
`android.onlyEnableUnitTestForTheTestedBuildType=false`:

```powershell
./gradlew.bat :app:testDebugUnitTest :app:testReleaseUnitTest --console=plain
```

El test exclusivo de release verifica timeouts, ausencia de diagnósticos,
redirects y reintentos automáticos. El APK release generado sigue sin firma.

## Sesión local y almacenamiento seguro

`SessionTokens` contiene credenciales opacas y oculta su contenido en toString.
No es un DTO de la API ni interpreta claims JWT. `SessionTokenStore` define
lectura, escritura y borrado; los errores se normalizan sin adjuntar secretos.

`KeystoreSessionTokenStore` cifra ambos tokens con AES-256-GCM, IV aleatorio
nuevo y etiqueta de autenticación. La clave se genera en Android Keystore,
sin exportarla ni guardarla en archivos. El registro versionado se escribe
mediante AtomicFile en `noBackupFilesDir/session/tokens.v1`, con límite de tamaño.
No hay fallback a texto plano. Corrupción o pérdida de clave rechazan y eliminan
el registro. El borrado intenta retirar archivo y clave, y comunica fallos.
Las operaciones de archivo y Keystore se ejecutan en Dispatchers.IO.

`SessionManager` serializa el ciclo local: devuelve tokens solo para validación,
activa una sesión únicamente al recibir credenciales ya validadas y después de
persistirlas, y cierra el estado local al borrar o detectar un fallo de lectura.
Ninguna pantalla llama a la activación. La restauración valida `/auth/me` antes
de abrir el área privada; encontrar un archivo no basta para iniciar sesión.

Backups deshabilitados y reglas explícitas de exclusión para backup y traslado;
los tokens permanecen además fuera de los directorios respaldables. DataStore
queda reservado a preferencias no sensibles. Los tests JVM cubren cifrado,
integridad y ciclo local; las pruebas con Android Keystore y AtomicFile reales
están en androidTest, con alias y directorio aislados de los datos de la app.

## Formulario de acceso

`LoginRoute` obtiene AuthViewModel mediante Hilt en el destino Login y observa
su StateFlow con Lifecycle. `LoginScreen` recibe estado y callbacks; el grafo
recibe su contenido de login para poder probarlo sin depender de Hilt.

`AuthRepository` define disponibilidad, login, restauración y logout.
Hilt enlaza `RemoteAuthRepository`; el formulario se habilita al configurar
una URL válida de la variante. No existe acceso ficticio ni sesión de demostración.

El ViewModel valida campos obligatorios, evita envíos duplicados y convierte
fallos en mensajes seguros. No contiene contraseñas en su UI state ni SavedState.
La contraseña vive en un TextFieldState recordado sin saver, se oculta mediante
OutlinedSecureTextField y se vacía al enviar o recibir ON_STOP. No se altera el
contenido de la contraseña. El repositorio aplica los límites del contrato:
usuario hasta 50 caracteres y contraseña hasta 200.
Las representaciones de credenciales y diagnóstico UI censuran datos personales.

La navegación sigue observando SessionManager como única fuente del estado de
sesión. El ViewModel no abre Dashboard por una respuesta aislada. Las
limitaciones vigentes y la conexión real pendiente se resumen en
[Limitaciones conocidas](docs/LIMITACIONES.md).
