# Hotel Manager

Aplicacion Android nativa para la gestion diaria de un hotel pequeno o mediano:
habitaciones, huespedes, reservas y check-in / check-out, con todos los datos
guardados en el propio dispositivo.

## Funcionalidades

**Panel**
- Porcentaje de ocupacion del hotel y reparto de habitaciones por estado.
- Reservas activas, huespedes registrados e ingresos del mes en curso.
- Lista de llegadas y salidas previstas para el dia de hoy.

**Habitaciones**
- Alta, edicion y borrado de habitaciones (numero, tipo, capacidad, precio, notas).
- Cinco tipos: individual, doble, twin, triple y suite.
- Estados: disponible, ocupada, limpieza y mantenimiento, con cambio rapido y filtros.
- El numero de habitacion es unico y no se puede borrar una habitacion con reservas.

**Huespedes**
- Ficha con nombre, documento, telefono, email y notas.
- Buscador por nombre, documento o telefono.
- El documento de identidad es unico.

**Reservas**
- Creacion con seleccion de huesped, fechas y habitacion.
- El desplegable de habitaciones solo ofrece las que estan **realmente libres** en
  las fechas elegidas; el motor de reservas vuelve a comprobar los solapes antes
  de guardar.
- Calculo automatico de noches e importe total.
- Ciclo completo: confirmada -> check-in -> check-out, mas cancelacion.
- El check-in marca la habitacion como ocupada y el check-out la deja en limpieza.

## Arquitectura

```
app/src/main/java/com/hotel/manager/
├── domain/          Modelos y reglas de negocio (Kotlin puro, sin Android)
├── data/local/      Room: entidades, DAOs, conversores y base de datos
├── data/repository/ HotelRepository: unico punto de acceso a los datos
├── di/              Contenedor de dependencias manual
└── ui/              Compose: tema, navegacion, pantallas y ViewModels
```

- **MVVM unidireccional**: la UI observa `StateFlow` expuestos por los ViewModels,
  que a su vez leen `Flow` del repositorio. Cualquier cambio en la base de datos
  se refleja solo en pantalla.
- **Reglas de negocio aisladas** en `domain/BookingRules.kt`, sin dependencias de
  Android, para poder cubrirlas con tests unitarios normales (JVM).
- **Inyeccion de dependencias manual** (`AppContainer`), suficiente para el tamano
  del proyecto y sin coste de compilacion adicional.

### Stack

| Componente | Version |
|---|---|
| Kotlin | 2.0.21 |
| Jetpack Compose | BOM 2024.10.01, Material 3 |
| Room | 2.6.1 (con KSP) |
| Navigation Compose | 2.8.4 |
| Android Gradle Plugin | 8.7.3 |
| minSdk / targetSdk | 26 / 35 |

## Compilar

Requiere JDK 17 y el SDK de Android (plataforma 35). Desde la raiz del proyecto:

```bash
./gradlew testDebugUnitTest   # tests unitarios
./gradlew assembleDebug       # APK de debug en app/build/outputs/apk/debug/
./gradlew installDebug        # instalar en un dispositivo o emulador conectado
```

Tambien se puede abrir la carpeta directamente en Android Studio.

El flujo de GitHub Actions (`.github/workflows/android.yml`) ejecuta los tests,
compila el APK de debug en cada push y lo publica como artefacto de la ejecucion.

## Datos de ejemplo

La primera vez que arranca, la app crea seis habitaciones, dos huespedes y dos
reservas de ejemplo para que el panel no aparezca vacio. A partir de ahi los datos
son los que se introduzcan desde la propia aplicacion; nada sale del dispositivo.
