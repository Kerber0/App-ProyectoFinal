# Correspondencias de permisos de interfaz

Fuente contractual: [OpenAPI local](api/openapi_dorna_api5.json), versión 0.20.3-candidato. Verificación contra código local; no acredita despliegue ni comportamiento del servidor real.

## Reglas comunes

Todos los módulos empresariales requieren sesión autenticada, empresa seleccionada y lectura EMPRESA. En las tablas se omite ese requisito común. `+` significa que se requieren todos los permisos; las alternativas se indican expresamente. LECTURA, ESCRITURA y ADMIN permiten leer el permiso concreto; ADMIN de un permiso no concede otros. Los nombres se comparan exactamente. Roles informativos y catálogo de permisos no sustituyen los permisos efectivos de `GET /empresas/{empresa}/permisos`.

`navigation/ModuleNavigation.kt` contiene el registro de entradas verificadas. `ui/DornaApp.kt` suministra el conjunto permitido a `DornaNavigation`; menú, accesos directos y navegación utilizan ese conjunto. Las rutas y ViewModels conservan sus guardas de contexto y acciones. La ausencia de una entrada en el registro deniega acceso empresarial; añadir una ruta o un nombre de permiso no la habilita automáticamente. El servidor valida cada operación y pertenencia del recurso.

## Menú y pantallas

Rutas de contrato relativas a `/empresas/{empresa}` salvo indicación expresa.

| Entrada | Lectura adicional | Contrato y alcance implementado |
| --- | --- | --- |
| Inicio / Más | Ninguna | Panel `GET /dashboard` y contenedor de menú; acceso al contenedor no concede acceso a sus módulos ni a todos los indicadores |
| Clientes | CLIENTES | `/clientes`, `/{id}`, `/{id}/contactos`, `/{id}/direcciones` |
| Proveedores | PROVEEDORES | `/proveedores`, `/{id}`; sin habilitar pedidos por disponer solo del permiso base |
| Obras | OBRAS | `/obras`, `/{id}`; relaciones con permisos adicionales en tabla siguiente |
| Presupuestos | PRESUPUESTOS | `/presupuestos`, `/{id}`, líneas; no habilita edición |
| Pedidos | PEDIDOS + PROVEEDORES | `/pedidos-proveedor`, `/{id}`; líneas requieren ARTICULOS |
| Albaranes | ALBARANES_CLIENTE + CLIENTES + FACTURAS_CLIENTE, o ALBARANES_PROVEEDOR + PROVEEDORES + FACTURAS_PROVEEDOR | `/albaranes-cliente` o `/albaranes-proveedor`; cada tipo se habilita por separado |
| Facturas | FACTURAS_CLIENTE o FACTURAS_PROVEEDOR | `/facturas-cliente` o `/facturas-proveedor`, detalle y líneas; tipos independientes |
| Cobros | FACTURAS_CLIENTE + COBROS | `/cobros`, `/{id}` |
| Pagos | FACTURAS_PROVEEDOR + PAGOS | `/pagos`, `/{id}` |
| Vencimientos | Una de las parejas anteriores | `/vencimientos-cliente` o `/vencimientos-proveedor`; cada ámbito conserva su permiso |
| Empleados | OPERARIOS | `/operarios`, `/{id}`; no administración de cuentas |
| Mis ausencias | TRABAJO_PROPIO | `/mi-trabajo/empleado` y `/mi-trabajo/ausencias`; vínculo propio activo verificado antes de consultar cada página |
| Documentos | DOCUMENTOS + OBRAS, o DOCUMENTOS + PRESUPUESTOS | Documentos y archivos de obra, archivos de presupuesto; exige seleccionar recurso, no listado general de toda la empresa |
| Informes | INFORMES y al menos una fuente elegible | Seis informes o consultas operativas relacionadas según tabla siguiente; no concede acceso global a todas las fuentes |
| Perfil / Configuración | Sin empresa ni permiso empresarial | Requieren autenticación. Perfil mínimo `/auth/me`, contexto recibido y ajustes locales; no administración de usuarios/roles |

Sin autenticación el conjunto privado está vacío. Sin lectura EMPRESA solo se permiten Perfil y Configuración; Inicio puede actuar como retorno al selector de empresa sin mostrar datos empresariales.

## Acciones y secciones dependientes

| Pantalla / acción | Permisos y condiciones adicionales al acceso base | Evidencia local / contrato |
| --- | --- | --- |
| Inicio: consultar indicadores del panel | INFORMES + FACTURAS_CLIENTE + FACTURAS_PROVEEDOR + COBROS + PAGOS + OBRAS + PRESUPUESTOS | Descripción de `GET /dashboard`. `canReadDashboard` y `DashboardViewModel` exigen la pareja completa de contexto y los ocho permisos antes de consultar. Inicio conserva su función de raíz segura. Sin filtrado local por indicador; el endpoint devuelve un agregado autorizado completo |
| Obras: contactos | CLIENTES | `WorksViewModel.contacts`, `/obras/{id}/contactos` |
| Obras: presupuestos / documentos / observaciones | PRESUPUESTOS / DOCUMENTOS / OBSERVACIONES respectivamente | `WorksViewModel` valida cada relación; documentos y observaciones bajo obra seleccionada |
| Crear / resolver observación | Escritura OBRAS y OBSERVACIONES, además de lectura de ambos; online, repositorio disponible, obra y estado válidos, sin envío pendiente o incierto | `WorksViewModel.canWriteObservations`, `openObservationForm`, `submitObservation`; POST `/obras/{obra}/observaciones`, PUT `/{id}/resolucion`. Resolución exige observación ABIERTA. Sin permiso por nombre de rol; restricciones adicionales ADMIN del servidor siguen siendo autoridad final |
| Pedidos / albaranes: líneas | ARTICULOS | `OrdersViewModel`, `DeliveryViewModel`; endpoints de líneas documentados. Su ausencia no impide ver cabecera |
| Facturas: saldo y movimientos | COBROS para cliente, PAGOS para proveedor | `canReadInvoiceBalance`, `InvoiceViewModel`; `/{id}/saldo` y `/{id}/cobros` o `/{id}/pagos` |
| Empleados: asignaciones | OBRAS | `canReadEmployeeAssignments`; `/operarios/{id}/asignaciones`, período válido; sin habilitar histórico de partes ni escrituras |
| Documentos: metadatos, descargar, abrir, compartir | Fuente permitida, recurso actual, contenido verificado y autorización vigente del propietario | `documentSources`, `DocumentsViewModel`; `/obras/{obra}/documentos` y `/documentos/{tipo}/{referencia}`, metadatos/contenido. Archivos tipo obras o presupuestos; URI privada temporal de lectura. Sin subir/eliminar |
| Informes: facturación cliente / proveedor | INFORMES + FACTURAS_CLIENTE / FACTURAS_PROVEEDOR | `reportKinds`; `/informes/facturacion-cliente`, `/informes/facturacion-proveedor` |
| Informes: cobros / saldos cliente | INFORMES + FACTURAS_CLIENTE + COBROS | `/informes/cobros`, `/informes/saldos-cliente` |
| Informes: pagos / saldos proveedor | INFORMES + FACTURAS_PROVEEDOR + PAGOS | `/informes/pagos`, `/informes/saldos-proveedor` |
| Informes: navegación a vencimientos / obras / presupuestos | INFORMES y pareja de tesorería / OBRAS / PRESUPUESTOS respectivamente | `reportRelatedSources`; destino conserva permiso independiente. No convertir consultas operativas en informes agregados |
| Gráficos dentro de Informes | Mismos permisos y resultado aplicado del informe | Proyección del resultado autorizado; sin GET adicional ni permiso GRAFICOS inventado |
| Clientes: actualizar, buscar, ordenar, paginar, detalle | Acceso base, estado compatible y espera de Retry-After terminada | `ClientsViewModel`; copia offline limita a primera página mínima guardada, sin búsqueda/orden/paginación/detalle. Actualizar sigue siendo acción explícita; conectividad no concede autorización |

Los filtros, pertenencia del ID a la página/recurso, estados de carga/error/cancelación, validez de fechas y contenido son condiciones adicionales; un permiso no los omite. Las restricciones de cada ViewModel y repositorio se mantienen como autoridad local de la acción, sin crear aquí un segundo coordinador de red.

## Entradas cerradas y límites

- CONTACTOS: sin listado independiente integrado y verificado. Contactos de cliente u obra permanecen en su ficha autorizada; el permiso textual CONTACTOS no abre un menú.
- OBSERVACIONES: sin listado global integrado. Consulta/escritura contextual desde Obras. No habilitar rutas de trabajo propio como si fueran equivalentes al ámbito de Obras.
- GRAFICOS: sin pantalla independiente integrada. Se muestran dentro de Informes autorizados.
- TESORERIA: ruta genérica sin correspondencia independiente; usar Cobros, Pagos o Vencimientos con sus parejas verificadas.
- Ausencias administrativas, gestión de cuentas/roles, fichaje/partes, CRUD empresarial, facturación gestionada y subida/eliminación documental no se habilitan por existir operaciones en OpenAPI. Fuera del alcance implementado/autorizado.
- La lista completa de permisos, incluso con nivel ADMIN, no abre las cuatro entradas anteriores. Se verifica en `ModuleNavigationTest` junto con pérdida de EMPRESA y permisos opcionales que no conceden acceso al módulo padre.

La consulta del panel aplica localmente todos los permisos requeridos, conserva empresa/período si se pierde solo un permiso del agregado y exige nueva consulta tras recuperarlo. La selección de empresa sigue esperando sus permisos efectivos y descarta respuestas de selecciones anteriores; 401/403 no reutilizan autorización previa. Sin sondeo de permisos o renovación automática por conectividad: una revocación remota se conoce al recibir contexto nuevo o una respuesta del servidor. Las rutas directas y el historial tras revocar OBRAS y COBROS están validados en `DornaNavigationTest` (perder COBROS conserva Facturas si FACTURAS_CLIENTE permanece autorizado). El servidor real y las restricciones que no puedan acreditarse con el contexto recibido siguen pendientes en [LIMITACIONES.md](LIMITACIONES.md).
