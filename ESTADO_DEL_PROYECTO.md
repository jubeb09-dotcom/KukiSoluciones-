# Estado de Kuki Soluciones

Se conservaron Kotlin, Jetpack Compose, Room/SQLite y el estilo turquesa del proyecto original.

## Mejoras incorporadas en esta entrega
- Ficha de cliente accesible desde la lista.
- Edición y guardado de nombre, teléfono, dirección y notas del cliente.
- Indicador en el inicio de cuotas vencidas de préstamos activos. El cálculo respeta las cuotas ya pagadas y el calendario de lunes a viernes.

## Funciones existentes que se conservaron
- Alta y búsqueda de clientes.
- Alta de préstamos y cálculo de interés/cuotas.
- Un préstamo activo por cliente.
- Registro de pagos y liquidación automática.
- Multas manuales y condonación.
- Registro de cortes diarios.

## Pendiente para una versión de producción
Estas tareas no se deben dar por terminadas todavía:
- Respaldo completo y restauración de la base de datos (incluida validación de integridad).
- Reportes contables con desglose exacto de capital e intereses por abono y conciliación de multas.
- Papelera y recuperación de clientes.
- Captura y almacenamiento de fotografías.
- Se agregó prueba de impresión Bluetooth Classic para el modelo identificado por autotest como PT210_UB, nombre `PT210_A834`, PIN `0000`, modo de comandos `ESC`. La prueba envía texto básico y no ejecuta corte de papel.
- Falta probar en el teléfono real, confirmar la conexión SPP y validar los comandos admitidos antes de implementar recibos completos.
- Pruebas de compilación, instalación y operación en un teléfono físico.

## Compilación
Abre la carpeta `KukiSoluciones` en Android Studio con JDK 17 y deja que Gradle descargue las dependencias. El ZIP no incluye APK ni Gradle Wrapper. No se pudo ejecutar una compilación Android en este entorno, por lo que esta entrega debe probarse en Android Studio antes de usarse con datos reales.
