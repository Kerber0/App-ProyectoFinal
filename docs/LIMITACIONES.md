# Limitaciones conocidas

Este documento recoge los pendientes vigentes para continuar el desarrollo.

## Integración y backend

- Configurar una URL HTTPS y un certificado definitivos, junto con cuentas de
  integración autorizadas.
- Validar contra el servidor real el inicio y restauración de sesión, renovación,
  cierre, revocación, permisos parciales, cambio de empresa y aislamiento entre
  cuentas y empresas.
- Verificar consultas, filtros, orden, paginación, fechas, valores nulos,
  decimales y códigos de error con datos empresariales autorizados.
- Validar online la creación y resolución de observaciones, incluidos conflictos,
  rechazo y recuperación después de resultados inciertos. Android no reintenta
  escrituras automáticamente.
- Confirmar el contrato adicional `GET /api/v1/auth/me/roles`, acordado para el
  cliente pero no incluido en el OpenAPI.

## Alcance funcional pendiente

- Completar o delimitar por contrato los agregados de dashboard e informes.
- Acreditar contactos y direcciones de proveedores, responsable y personal
  asignado a obras, y asociaciones documentales todavía no cubiertas.
- Resolver las semánticas financieras que el contrato no define: moneda, base
  imponible, unidades de IVA y descuento, conciliación, corte temporal y alcance
  de previsiones.
- Confirmar el alcance administrativo de empleados y ausencias sin exponer datos
  de gestión sensibles.
- Mantener Room como copia mínima y caducable de consulta. No hay login offline,
  cola de escrituras ni sincronización general en segundo plano.

## Distribución y validación de destino

- Sustituir el identificador, nombre, icono y versión provisionales cuando se
  apruebe la identidad de distribución.
- Configurar una firma productiva mediante un mecanismo seguro externo al
  repositorio. Los artefactos debug no establecen una identidad de publicación.
- Recorrer el release optimizado y autenticado contra el backend autorizado.
- Verificar dispositivo físico, API mínima, arm64 y páginas de 16 KB.
- Completar revisión manual con TalkBack, teclado o Switch Access, RTL, IME,
  multiventana, recreación autenticada y muerte del proceso.
- Realizar perfilado representativo de CPU, energía, frames, latencia y memoria.

## Evidencia local vigente

El 29/10/2026 se ejecutaron en modo offline `assembleDebug` y los 519 tests JVM
debug: 519 aprobados, sin fallos, errores ni omisiones. La evidencia histórica
incluye además pruebas instrumentadas anteriores, pero debe repetirse en el
destino adecuado cuando cambien código, contratos o configuración funcional.

La matriz mantenida de correspondencias entre permisos y pantallas está en
[MATRIZ_PERMISOS_UI_26A.md](MATRIZ_PERMISOS_UI_26A.md). El contrato local está en
[`api/openapi_dorna_api5.json`](api/openapi_dorna_api5.json) y debe mantenerse
sincronizado con el OpenAPI canónico del proyecto API.
