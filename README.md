# PanalSuite Mobile

App Android para **gestionar tickets de soporte** de una empresa con varias sucursales. Una persona crea un ticket cuando algo falla (por ejemplo, un computador o el inventario), y el equipo lo revisa, lo asigna, lo comenta y lo cierra.

Proyecto de la asignatura **Desarrollo de Aplicaciones Móviles (DSY1105)**, DuocUC. Evaluación Parcial 3.

## Integrantes

| Nombre | GitHub |
|---|---|
| Axel Contreras | WilliamDiaz9 |
| Alexis Encalada | alesi-lab |

## Repositorios

- App Android (este repo): https://github.com/WilliamDiaz9/EvPanalSuiteMobile
- Backend (microservicios): https://github.com/WilliamDiaz9/panalsuite-backend

## ¿Qué hace la app?

- **Selector de usuario**: la app entra directo con el último usuario que se usó (se guarda en el teléfono con DataStore) y se puede cambiar de rol desde la lista de tickets. Si no hay ninguno guardado, entra como Admin.
- **Lista de tickets** según el rol de la persona.
- **Crear ticket** con título, descripción, categoría, sucursal y prioridad. El formulario valida los campos.
- **Detalle del ticket**: cambiar el estado, asignarlo a un resolutor, agregar comentarios y ver el historial.
- **Eliminar** tickets y comentarios, según el rol.
- **Panel de seguimiento** (Supervisor y Admin): total de tickets, cuántos están sin responsable o son críticos, tickets por estado y carga de cada resolutor.
- **Estado de proveedores**: pantalla que consulta por internet si GitHub, Twilio y New Relic están funcionando.
- **Notificaciones**: la app avisa cuando se crea un ticket o cambia su estado.

### Roles y permisos

| Rol | Qué puede hacer |
|---|---|
| Solicitante | Crear tickets y ver los suyos. |
| Resolutor | Ver los tickets asignados a él y los que aún no tienen responsable. Solo cambia el estado de los suyos. |
| Supervisor | Crear tickets, ver todos, asignar, cambiar estado y ver el panel. Puede borrar cualquier comentario. |
| Admin | Ver todos, asignar y cambiar estado. Es el único que puede **eliminar tickets**. |

### Usuarios de prueba

Todos tienen la contraseña `1234`.

| Usuario | Rol |
|---|---|
| benjamin | Solicitante |
| joaquin | Resolutor |
| alexis | Supervisor |
| axel | Admin |

## Tecnologías usadas

**App Android**
- Kotlin
- Jetpack Compose y Material 3 (la interfaz)
- Navigation Compose (cambiar entre pantallas)
- ViewModel y StateFlow (el estado de cada pantalla)
- Retrofit y Gson (llamadas a los servicios)
- Corrutinas (para no bloquear la pantalla mientras se espera una respuesta)
- DataStore (guardar la sesión en el teléfono)
- Notificaciones de Android (recurso nativo)

**Backend**
- Java 17 y Spring Boot 3
- Maven
- Spring Data JPA
- Base de datos H2 (archivo local). Opcional: PostgreSQL en Neon.

**Herramientas**
- Android Studio, Git y GitHub

## Arquitectura

La app tiene tres capas: la pantalla (UI), el ViewModel que guarda el estado, y el repositorio que habla con los servicios.

```mermaid
flowchart LR
    subgraph Celular["App Android"]
        UI["Pantallas (Compose)"] --> VM["ViewModel"]
        VM --> REPO["Repositorio"]
        REPO --> RET["Retrofit"]
        VM --> DS["DataStore (sesión)"]
    end

    RET -->|"HTTP :8081"| USERS["users-service"]
    RET -->|"HTTP :8082"| TICKETS["tickets-service"]
    RET -->|"HTTPS"| EXT["API externa: estado de proveedores"]
    TICKETS -->|"valida usuario y rol"| USERS
    USERS --> DB1[("H2: users")]
    TICKETS --> DB2[("H2: tickets")]
```

## Flujo de la app

```mermaid
flowchart TD
    A["Splash"] --> B{"¿Hay usuario guardado?"}
    B -- Sí --> C["Entra con el último usuario/rol usado"]
    B -- No --> D["Entra como Admin por defecto"]
    C --> E["Lista de tickets"]
    D --> E
    E -->|"selector de usuario"| F["Cambia de rol y lo guarda"]
    F --> E
    E --> G["Detalle del ticket"]
    E --> H["Crear ticket"]
    E --> I["Estado de proveedores"]
    E --> J["Panel supervisor"]
    H -->|"se crea el ticket"| N1["Notificación: ticket creado"]
    H --> G
    G -->|"cambio de estado"| N2["Notificación: ticket actualizado"]
```

## Servicios (backend)

La app no guarda los tickets en el celular: los pide a dos microservicios que corren en el computador.

| Servicio | Puerto | Para qué sirve |
|---|---|---|
| users-service | 8081 | Usuarios, roles y login |
| tickets-service | 8082 | Tickets, comentarios e historial |

`tickets-service` le pregunta a `users-service` quién es cada usuario y qué rol tiene.

### Endpoints de users-service (8081)

| Método | Ruta | Qué hace |
|---|---|---|
| POST | `/api/auth/login` | Iniciar sesión (disponible en el backend; la app usa el selector de usuario) |
| GET | `/api/users` | Listar usuarios (se puede filtrar con `?role=RESOLVER`) |
| GET | `/api/users/{id}` | Ver un usuario |

### Endpoints de tickets-service (8082)

| Método | Ruta | Qué hace |
|---|---|---|
| GET | `/api/tickets` | Listar tickets (filtros: `status`, `requesterId`, `assigneeId`) |
| GET | `/api/tickets/{id}` | Ver un ticket |
| POST | `/api/tickets` | Crear un ticket |
| PUT | `/api/tickets/{id}` | Editar un ticket |
| PATCH | `/api/tickets/{id}/status` | Cambiar el estado |
| PATCH | `/api/tickets/{id}/assign` | Asignar a un resolutor |
| POST | `/api/tickets/{id}/comments` | Agregar un comentario |
| DELETE | `/api/tickets/{id}?userId=` | Eliminar un ticket (solo Admin) |
| DELETE | `/api/tickets/{id}/comments/{commentId}?userId=` | Eliminar un comentario (Admin, Supervisor o el autor) |

### API externa

La pantalla **Servicios** consulta el estado de GitHub, Twilio y New Relic con sus páginas de estado públicas (`/api/v2/status.json`). Según la respuesta muestra un punto de color: verde (todo bien), amarillo (falla parcial), rojo (caída) o gris (sin información).

## Cómo ejecutar el proyecto

### Lo que se necesita
- Android Studio
- JDK 17 o 21
- Maven
- Un emulador o un celular Android con depuración USB

### 1. Levantar el backend

Descargar o clonar el repo del backend y abrir **dos terminales**, una por servicio. Siempre en este orden:

```
cd panalsuite-backend/users-service
mvn spring-boot:run
```

```
cd panalsuite-backend/tickets-service
mvn spring-boot:run
```

Para comprobar que funcionan, abrir en el navegador:
- http://localhost:8081/api/users
- http://localhost:8082/api/tickets

### 2. Correr la app

1. Clonar este repo y abrirlo en Android Studio.
2. Esperar a que termine el Sync de Gradle.
3. Elegir un dispositivo y pulsar **Run**.

**En el emulador** no hay que hacer nada más: la app usa la dirección `10.0.2.2`, que es el computador visto desde el emulador.

**En un celular real** conectado por USB, hay que ejecutar esto una vez cada vez que se conecta el cable:

```
adb reverse tcp:8081 tcp:8081
adb reverse tcp:8082 tcp:8082
```

La app detecta sola si está en un emulador o en un celular y elige la dirección correcta.

## Pruebas unitarias

Los tests están en `app/src/test/` y se hicieron con **JUnit 4**, **MockK** (para crear servicios falsos sin usar internet), **kotlinx-coroutines-test** (para probar corrutinas) y **Kotest** (para escribir las comparaciones, por ejemplo `shouldBe`).

Hay **64 tests** y todos pasan. Se prueba la lógica de la app: ViewModels, Repositories, permisos por rol y manejo de errores de la API.

| Archivo de test | Qué prueba | Tests |
|---|---|---|
| `AuthViewModelTest` | Qué usuario está activo y cómo se guarda la sesión | 6 |
| `TicketViewModelTest` | Cargar, cambiar estado, asignar, comentar y eliminar tickets | 11 |
| `CreateTicketViewModelTest` | Formulario de crear ticket y sus validaciones | 9 |
| `ProviderStatusViewModelTest` | Pantalla de estado de proveedores (API externa) | 2 |
| `AuthRepositoryTest` | Login y lista de usuarios | 5 |
| `TicketRepositoryTest` | CRUD de tickets contra el servicio | 8 |
| `ProviderStatusRepositoryTest` | Consulta a las páginas de estado | 5 |
| `PermissionsTest` | Qué puede hacer cada rol | 11 |
| `ApiErrorsTest` | Convertir errores técnicos en mensajes simples | 6 |
| `ExampleUnitTest` | Test de ejemplo que trae Android Studio | 1 |

### Cobertura

La cobertura se midió con **Run Tests with Coverage** de Android Studio:

| Capa | Cobertura de líneas |
|---|---|
| `repository` | 100% |
| `viewmodel` | 99% |
| `model` | 98% |

El total del proyecto es más bajo (32%) porque las pantallas de Compose (`ui`), la creación de objetos (`di`) y las notificaciones (`util`) no se prueban con tests unitarios. Los tests se enfocan en ViewModel y Repository, que es la lógica de la app.

![Cobertura de los tests](docs/cobertura-tests.png)

Para correrlos: en Android Studio, clic derecho sobre la carpeta `com (test)` y elegir **Run 'Tests in 'com''**.

## APK firmado

El APK de release está firmado con una llave **solo académica** (no sirve para publicar en Play Store).

| Archivo | Ubicación |
|---|---|
| APK firmado | `release/PanalSuite-release.apk` |
| Llave (keystore) | `app/panalsuite-academico.jks` |

- **Alias de la llave:** `panalsuite`
- **Contraseña (solo académica):** `duoc2026`

Se generó en Android Studio con **Build → Generate Signed App Bundle / APK… → APK → release**.

### Archivos en el repositorio

![APK y llave en GitHub](docs/apk-jks-github.png)

### Verificación de la firma

Se comprobó con `apksigner verify`, que indica `Verifies` y muestra el certificado de la llave (`CN=Axel, OU=DuocUc`):

![Verificación de la firma del APK](docs/apk-firmado-verificacion.png)

## Estructura del proyecto

```
app/src/main/java/com/duoc/evpanalsuitemobile/
├── data/
│   ├── local/        Guardar la sesión (DataStore)
│   └── remote/       Retrofit y las interfaces de los servicios
├── di/               Crea los objetos que usa la app
├── model/            Clases de datos (Ticket, User, Role...) y permisos
├── repository/       Piden los datos a los servicios
├── viewmodel/        Estado de cada pantalla
├── ui/               Pantallas, tema y navegación
└── util/             Notificaciones y funciones de ayuda
```

## Control de versiones

El trabajo se hizo con Git y GitHub entre los dos integrantes. Las tareas se repartieron así:

- **Axel Contreras**: pantallas, integración con los microservicios, API externa, almacenamiento local y backend.
- **Alexis Encalada**: notificaciones y tests unitarios (permisos por rol, manejo de errores de la API y estado de proveedores).
