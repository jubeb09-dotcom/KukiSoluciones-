# Kuki Soluciones — proyecto Android nativo

Proyecto Android nativo en Kotlin + Jetpack Compose con persistencia local Room/SQLite.

## Abrir y compilar
1. Instala Android Studio y un JDK 17.
2. Abre la carpeta `KukiSoluciones` desde Android Studio.
3. Permite la sincronización de Gradle (requiere conexión a Internet para descargar dependencias).
4. Conecta un teléfono Android (API 26 o superior) o crea un emulador.
5. Ejecuta la configuración `app`.

La configuración usa Android Gradle Plugin 8.7.3, compileSdk 35 y minSdk 26. Este paquete fuente no incluye un APK compilado ni Gradle Wrapper.

## Funciones implementadas en esta versión
- Panel con conteo de clientes, préstamos activos y liquidados, y cobros registrados hoy.
- Alta y búsqueda local de clientes.
- Alta de préstamos con capital, tasa de interés y número de cuotas.
- Regla de un solo préstamo activo por cliente.
- Calendario de cuotas de lunes a viernes: primera cuota el siguiente día hábil y sin vencimientos en fin de semana.
- Cálculo del interés, total y cuota; el capital original se conserva por separado.
- Registro de cobros por una o varias cuotas, con historial de pagos en base local y liquidación automática al completar las cuotas.
- Multas manuales de $30 MXN y condonación con registro de auditoría.
- Registro de cortes diarios con el total recibido.

## Pendiente antes de considerar la aplicación lista para operación
- Pruebas de compilación y ejecución en Android Studio y pruebas funcionales en un teléfono real.
- Desglose contable exacto de capital/interés por pago y reportes completos.
- Edición/ficha detallada de cliente, papelera y restauración.
- Respaldo y restauración manual de la base de datos.
- Cortes con desglose y bloqueo/inmutabilidad de periodos cerrados.
- Cámara/galería y adjuntos.
- Impresión Bluetooth en PT-210. No se implementa envío a impresora hasta verificar el protocolo exacto con el manual o una prueba controlada; no se debe asumir ESC/POS.

## Datos y privacidad
Los datos se guardan localmente en el dispositivo mediante Room/SQLite. Desinstalar la app puede eliminar los datos locales; crea un respaldo externo cuando esa función esté disponible. No uses esta versión como único registro contable hasta completar las pruebas y el sistema de respaldo.


## Impresora GOOJPRT PT-210_UB
Se agregó una primera integración de prueba por Bluetooth Classic (SPP/RFCOMM), buscando el dispositivo emparejado `PT210_A834` (PIN indicado en el autotest: `0000`). Envía inicialización ESC y texto ASCII de prueba, sin comando de corte. En Android 12 o superior solicita permiso Bluetooth Connect/Scan.
**Validación pendiente:** probar en el teléfono y en la impresora física. El autotest indica `Cmd Type: ESC`, pero no garantiza que todos los comandos ESC/POS extendidos estén implementados. La prueba inicial evita caracteres acentuados y funciones avanzadas hasta verificar el comportamiento real.
