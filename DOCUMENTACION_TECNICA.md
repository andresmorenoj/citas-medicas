# Documentación técnica
## Caso de estudio – Sistema de gestión de citas médicas en la nube
**Clínica Sur Salud – Soacha, Cundinamarca**

- **Estudiante:** Andres Felipe Moreno Jimenez
- **Asignatura:** Lenguajes de programación
- **Enlace del despliegue:** https://citas-medicas-ujgy.onrender.com
- **Repositorio:** https://github.com/andresmorenoj/citas-medicas

---

## 0. Análisis de requerimientos

### 0.1 Problemática
La clínica agenda las citas por teléfono y en hojas de cálculo. Esto ha causado:

| Problema actual | Solución en el sistema |
|---|---|
| Pérdida de información | Los datos se guardan en una base de datos relacional mediante JPA/Hibernate, con validaciones antes de guardar. |
| Duplicidad de citas | Regla de negocio en `CitaService`: un médico o un paciente no pueden tener dos citas **PROGRAMADAS** en la misma fecha y hora (HTTP 409). El documento del paciente es único. |
| Retrasos en la atención | El paciente solicita la cita directamente por la API y el médico consulta su agenda ordenada por fecha y hora. |
| Dificultad para consultar historiales | Las citas canceladas **no se borran**: cambian a estado `CANCELADA`. Así se conserva el historial completo de cada paciente (`GET /citas/paciente/{id}`). Tampoco se permite borrar un paciente o médico que tenga citas. |

### 0.2 Requerimientos funcionales por actor

| Actor | Necesidad | Endpoint |
|---|---|---|
| Paciente | Registrarse | `POST /pacientes` |
| Paciente | Consultar citas | `GET /citas/paciente/{pacienteId}` |
| Paciente | Solicitar citas | `POST /citas` |
| Paciente | Cancelar citas | `DELETE /citas/{id}` |
| Médico | Visualizar agenda | `GET /citas/medico/{medicoId}` |
| Médico | Consultar pacientes | `GET /pacientes`, `GET /pacientes/{id}` |
| Médico | Administrar disponibilidad | `PUT /citas/{id}` (reprogramar), `PATCH /citas/{id}/atender`, validación de horario libre |
| Administración | Reportes | `GET /citas`, `GET /medicos?especialidad=` |
| Administración | Disponibilidad | `GET /citas/medico/{medicoId}` (horarios ocupados por médico) |
| Administración | Control centralizado | CRUD completo de pacientes, médicos y citas en una sola API y base de datos |

### 0.3 Requerimientos no funcionales
- Aplicación construida con Spring Boot, empaquetada en un JAR ejecutable.
- Arquitectura MVC y en capas (Controller → Service → Repository → Base de datos).
- API REST documentada con Swagger (OpenAPI).
- Desplegada en la nube (Render).
- Validación de los datos de entrada y respuestas de error claras en JSON.

### 0.4 Reglas de negocio
1. El documento del paciente es único y numérico (6 a 12 dígitos). El teléfono tiene de 7 a 10 dígitos y el correo debe ser válido.
2. Una cita nueva queda en estado `PROGRAMADA`.
3. No se puede crear una cita con fecha anterior a hoy.
4. Un médico no puede tener dos citas programadas a la misma fecha y hora. Lo mismo aplica para un paciente.
5. Solo se pueden reprogramar, atender o cancelar las citas en estado `PROGRAMADA`.
6. Cancelar una cita cambia su estado a `CANCELADA` y libera el horario.
7. No se puede eliminar un paciente o un médico que tenga citas registradas.

---

## 1. Arquitectura: diagrama

### 1.1 Diagrama de capas

```
 ┌──────────────────────────────┐
 │           Cliente            │   Swagger UI, Insomnia, Postman, navegador
 └──────────────┬───────────────┘
                │  HTTP + JSON
                ▼
 ┌──────────────────────────────┐
 │   API REST  (Controller)     │   PacienteController, MedicoController, CitaController
 │   + ManejadorErrores         │   Recibe la petición, valida (@Valid) y responde
 └──────────────┬───────────────┘
                ▼
 ┌──────────────────────────────┐
 │          Service             │   PacienteService, MedicoService, CitaService
 │                              │   Lógica y reglas de negocio, transacciones
 └──────────────┬───────────────┘
                ▼
 ┌──────────────────────────────┐
 │         Repository           │   PacienteRepository, MedicoRepository, CitaRepository
 │   (Spring Data JPA)          │   Acceso a datos (JpaRepository)
 └──────────────┬───────────────┘
                │  JPA / Hibernate (SQL)
                ▼
 ┌──────────────────────────────┐
 │       Base de datos H2       │   Tablas: pacientes, medicos, citas
 └──────────────────────────────┘

   Model (entidades Paciente, Medico, Cita) → usado por todas las capas
```

```mermaid
flowchart TD
    A[Cliente<br/>Swagger UI / Insomnia] -->|HTTP JSON| B[API REST<br/>Controllers]
    B --> C[Service<br/>Reglas de negocio]
    C --> D[Repository<br/>Spring Data JPA]
    D -->|Hibernate| E[(Base de datos H2)]
```

### 1.2 Relación con el patrón MVC
| Componente MVC | Implementación en el proyecto |
|---|---|
| **Model** | Paquete `model`: entidades JPA `Paciente`, `Medico`, `Cita` y el enum `EstadoCita`. |
| **View** | En una API REST la vista es la **respuesta JSON** que consume el cliente (Swagger UI). |
| **Controller** | Paquete `controller`: clases `@RestController` que reciben las peticiones HTTP y delegan en los servicios. |

Las capas **Service** y **Repository** separan la lógica de negocio del acceso a datos. Cada capa solo se comunica con la capa inmediatamente inferior. Las dependencias se inyectan **por constructor**.

### 1.3 Modelo entidad–relación

```mermaid
erDiagram
    PACIENTES ||--o{ CITAS : "tiene"
    MEDICOS   ||--o{ CITAS : "atiende"
    PACIENTES {
        BIGINT id PK
        VARCHAR nombre
        VARCHAR documento UK
        VARCHAR telefono
        VARCHAR correo
    }
    MEDICOS {
        BIGINT id PK
        VARCHAR nombre
        VARCHAR especialidad
        VARCHAR consultorio
    }
    CITAS {
        BIGINT id PK
        DATE fecha
        TIME hora
        VARCHAR estado
        BIGINT paciente_id FK
        BIGINT medico_id FK
    }
```

- Un **paciente** puede tener muchas **citas** (`@ManyToOne` desde `Cita`).
- Un **médico** puede tener muchas **citas** (`@ManyToOne` desde `Cita`).
- `estado` toma los valores `PROGRAMADA`, `ATENDIDA` o `CANCELADA`.

---

## 2. Código Spring Boot

### 2.1 Tecnologías
| Tecnología | Versión | Uso |
|---|---|---|
| Java | 17 | Lenguaje |
| Spring Boot | 4.2.1 | Framework principal |
| Spring Web MVC | – | Controladores REST |
| Spring Data JPA / Hibernate | – | Persistencia (ORM) |
| Jakarta Validation | – | Validación de datos de entrada |
| H2 Database | – | Base de datos en memoria |
| springdoc-openapi (Swagger UI) | 3.3.0 | Documentación y prueba de la API |
| Maven | 3.9 | Construcción y empaquetado |
| Docker | – | Contenedor para el despliegue en Render |

### 2.2 Paso a paso de la creación del proyecto
1. Se generó el proyecto en **Spring Initializr** (https://start.spring.io) con: Maven, Java 17, empaquetado JAR, `groupId=com.sursalud`, `artifactId=citas-medicas`, y las dependencias *Spring Web, Spring Data JPA, H2 Database y Validation*.
2. Se agregó la dependencia `springdoc-openapi-starter-webmvc-ui` en el `pom.xml` para tener Swagger.
3. Se crearon los paquetes `model`, `repository`, `service`, `controller`, `dto`, `exception` y `config`.
4. Se programaron las **entidades** con anotaciones JPA (`@Entity`, `@Id`, `@GeneratedValue`, `@ManyToOne`) y de validación (`@NotBlank`, `@Email`, `@Pattern`).
5. Se crearon los **repositorios** que extienden de `JpaRepository`. Esto da los métodos CRUD sin escribir SQL, y se agregaron *query methods* como `findByMedicoIdOrderByFechaAscHoraAsc`.
6. Se implementaron los **servicios** con las reglas de negocio y `@Transactional`.
7. Se implementaron los **controladores REST** con `@RestController`, `@GetMapping`, `@PostMapping`, `@PutMapping`, `@PatchMapping` y `@DeleteMapping`.
8. Se creó un **manejador global de errores** (`@RestControllerAdvice`) para responder con JSON y el código HTTP correcto.
9. Se configuró `application.properties` (H2, JPA, consola H2, Swagger y puerto) y `data.sql` con los datos iniciales.
10. Se escribieron las **pruebas automatizadas** con JUnit 5 y MockMvc.

### 2.3 Estructura del proyecto
```
citas-medicas/
├── pom.xml
├── Dockerfile
├── docs/capturas/                      # Evidencias (capturas de pantalla)
├── src/main/java/com/sursalud/citas/
│   ├── CitasMedicasApplication.java     # Clase principal (@SpringBootApplication)
│   ├── config/
│   │   └── OpenApiConfig.java           # Información de Swagger
│   ├── controller/                      # Capa Controller (API REST)
│   │   ├── PacienteController.java
│   │   ├── MedicoController.java
│   │   ├── CitaController.java
│   │   └── InicioController.java        # Redirige "/" a Swagger
│   ├── dto/
│   │   └── CitaRequest.java             # Datos de entrada para crear o reprogramar citas
│   ├── exception/
│   │   ├── RecursoNoEncontradoException.java   # → HTTP 404
│   │   ├── ReglaNegocioException.java          # → HTTP 409
│   │   └── ManejadorErrores.java               # @RestControllerAdvice
│   ├── model/                           # Capa Model (entidades JPA)
│   │   ├── Paciente.java
│   │   ├── Medico.java
│   │   ├── Cita.java
│   │   └── EstadoCita.java
│   ├── repository/                      # Capa Repository (Spring Data JPA)
│   │   ├── PacienteRepository.java
│   │   ├── MedicoRepository.java
│   │   └── CitaRepository.java
│   └── service/                         # Capa Service (lógica de negocio)
│       ├── PacienteService.java
│       ├── MedicoService.java
│       └── CitaService.java
├── src/main/resources/
│   ├── application.properties
│   └── data.sql                         # Datos iniciales
└── src/test/java/com/sursalud/citas/    # Pruebas automatizadas
```

### 2.4 Endpoints REST

**Pacientes** (`/pacientes`)
| Método | Ruta | Descripción | Respuesta |
|---|---|---|---|
| GET | `/pacientes` | Consultar todos los pacientes | 200 |
| GET | `/pacientes/{id}` | Consultar un paciente | 200 / 404 |
| POST | `/pacientes` | Crear (registrar) paciente | 201 / 400 / 409 |
| PUT | `/pacientes/{id}` | Actualizar paciente | 200 / 400 / 404 / 409 |
| DELETE | `/pacientes/{id}` | Eliminar paciente sin citas | 204 / 404 / 409 |

**Médicos** (`/medicos`)
| Método | Ruta | Descripción | Respuesta |
|---|---|---|---|
| GET | `/medicos` | Consultar médicos (filtro opcional `?especialidad=`) | 200 |
| GET | `/medicos/{id}` | Consultar un médico | 200 / 404 |
| POST | `/medicos` | Crear médico | 201 / 400 |
| PUT | `/medicos/{id}` | Actualizar médico | 200 / 400 / 404 |
| DELETE | `/medicos/{id}` | Eliminar médico sin citas | 204 / 404 / 409 |

**Citas** (`/citas`)
| Método | Ruta | Descripción | Respuesta |
|---|---|---|---|
| GET | `/citas` | Consultar todas las citas | 200 |
| GET | `/citas/{id}` | Consultar una cita | 200 / 404 |
| GET | `/citas/paciente/{pacienteId}` | Historial de citas de un paciente | 200 / 404 |
| GET | `/citas/medico/{medicoId}` | Agenda de un médico | 200 / 404 |
| POST | `/citas` | Crear (solicitar) cita | 201 / 400 / 404 / 409 |
| PUT | `/citas/{id}` | Reprogramar cita | 200 / 400 / 404 / 409 |
| PATCH | `/citas/{id}/atender` | Marcar cita como atendida | 200 / 404 / 409 |
| DELETE | `/citas/{id}` | Cancelar cita (estado `CANCELADA`) | 200 / 404 / 409 |

> **Nota:** el enunciado escribe `GET /médicos` con tilde. Se usó `/medicos` sin tilde porque las URL no deben llevar caracteres especiales.

**Ejemplo – crear paciente** (`POST /pacientes`)
```json
{
  "nombre": "Pedro Ruiz",
  "documento": "1098765432",
  "telefono": "3011112233",
  "correo": "pedro@correo.com"
}
```

**Ejemplo – crear cita** (`POST /citas`)
```json
{
  "pacienteId": 1,
  "medicoId": 1,
  "fecha": "2026-12-20",
  "hora": "09:00"
}
```

**Ejemplo de respuesta de error** (cita duplicada → 409)
```json
{
  "fecha": "2026-12-17T23:55:02.617999",
  "estado": 409,
  "error": "Conflict",
  "mensaje": "El médico ya tiene una cita programada el 2026-12-20 a las 09:00"
}
```

### 2.5 Buenas prácticas aplicadas
- **Separación en capas:** el controlador no accede al repositorio; toda la lógica está en el servicio.
- **Inyección de dependencias por constructor**, en lugar de `@Autowired` sobre atributos.
- **Códigos HTTP correctos:** 201 al crear, 204 al eliminar, 400 con datos inválidos, 404 si no existe el recurso y 409 cuando se incumple una regla de negocio.
- **Validación declarativa** con Jakarta Validation y mensajes en español.
- **Manejo centralizado de errores** con `@RestControllerAdvice`.
- **DTO (`CitaRequest`)** para que el cliente envíe solo los id del paciente y del médico.
- **Transacciones** (`@Transactional`) en las operaciones de escritura y `readOnly` en las consultas.
- **Enum** `EstadoCita` guardado como texto (`EnumType.STRING`).
- **Pruebas automatizadas** de servicios y endpoints.

---

## 3. Base de datos

Se eligió **H2**, la base de datos vista en clase. Funciona **en memoria** y no requiere instalación.

**Configuración (`application.properties`):**
```properties
spring.datasource.url=jdbc:h2:mem:sursalud
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=create
spring.jpa.show-sql=true
spring.jpa.defer-datasource-initialization=true
spring.sql.init.mode=always
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

- **Hibernate** crea automáticamente las tablas `pacientes`, `medicos` y `citas` a partir de las entidades (`ddl-auto=create`).
- **`data.sql`** inserta datos de prueba al iniciar: 3 médicos, 2 pacientes y 2 citas.
- **Consola H2:** `/h2-console` → JDBC URL `jdbc:h2:mem:sursalud`, usuario `sa`, sin contraseña.

**Operaciones CRUD con JPA:**
| Operación | Método de `JpaRepository` | Endpoint de ejemplo |
|---|---|---|
| Create | `save()` | `POST /pacientes` |
| Read | `findAll()`, `findById()` | `GET /pacientes`, `GET /pacientes/{id}` |
| Update | `save()` sobre una entidad existente | `PUT /pacientes/{id}` |
| Delete | `delete()` | `DELETE /pacientes/{id}` |

**Consultas SQL de verificación en la consola H2:**
```sql
SELECT * FROM PACIENTES;
SELECT * FROM MEDICOS;
SELECT * FROM CITAS;

-- Agenda de un médico con el nombre del paciente
SELECT c.FECHA, c.HORA, c.ESTADO, p.NOMBRE AS PACIENTE, m.NOMBRE AS MEDICO
FROM CITAS c
JOIN PACIENTES p ON p.ID = c.PACIENTE_ID
JOIN MEDICOS m ON m.ID = c.MEDICO_ID
ORDER BY c.FECHA, c.HORA;
```

> **Limitación:** al ser una base de datos en memoria, los datos se reinician cada vez que la aplicación se reinicia, también en Render. Para producción se cambiaría la URL de conexión a MySQL o PostgreSQL sin modificar el código, gracias a JPA.

---

## 4. Evidencia: Swagger, consumo de la API

**URL de Swagger:** `http://localhost:8080/swagger-ui.html` (local) o `https://citas-medicas-ujgy.onrender.com/swagger-ui.html` (Render)

Todas las pruebas se ejecutaron desde Swagger UI sobre la aplicación desplegada en Render. En cada figura se ve la URL pública `citas-medicas-ujgy.onrender.com` en la barra del navegador.

> **Nota sobre "Undocumented":** en las respuestas 201, 204, 400, 404 y 409, Swagger muestra la palabra *Undocumented* debajo del código. Solo indica que en la documentación de Swagger únicamente se declaró la respuesta 200; los códigos devueltos por la API son correctos.

### 4.1 Vista general de la API

![Figura 1a](docs/capturas/01-swagger-general-1.png)

![Figura 1b](docs/capturas/02-swagger-general-2.png)

**Figura 1.** Swagger UI en Render con los tres grupos de endpoints: Médicos, Pacientes y Citas.

### 4.2 Pacientes

![Figura 2](docs/capturas/03-get-pacientes.png)

**Figura 2.** `GET /pacientes`: consulta de todos los pacientes. Responde **200** con los 2 pacientes iniciales.

![Figura 3](docs/capturas/04-post-paciente-201.png)

**Figura 3.** `POST /pacientes`: registro del paciente Pedro Ruiz. Responde **201 Created** con el id 3 asignado por la base de datos.

![Figura 4](docs/capturas/05-post-paciente-duplicado-409.png)

**Figura 4.** `POST /pacientes` con el mismo documento. Responde **409 Conflict**: "Ya existe un paciente con el documento 1098765432". Se evita la duplicidad de pacientes.

![Figura 5](docs/capturas/06-post-paciente-invalido-400.png)

**Figura 5.** `POST /pacientes` con datos inválidos. Responde **400 Bad Request** con un mensaje por cada campo incorrecto (nombre, documento, teléfono y correo).

![Figura 6](docs/capturas/07-get-paciente-por-id.png)

**Figura 6.** `GET /pacientes/3`: consulta de un paciente por id. Responde **200**.

![Figura 7a](docs/capturas/08-put-paciente-1.png)

![Figura 7b](docs/capturas/09-put-paciente-2.png)

**Figura 7.** `PUT /pacientes/3`: actualización del teléfono del paciente a 3205556677. Responde **200** con los datos actualizados.

### 4.3 Médicos

![Figura 8](docs/capturas/10-get-medicos.png)

**Figura 8.** `GET /medicos`: consulta de todos los médicos. Responde **200** con los 3 médicos iniciales.

![Figura 9](docs/capturas/11-get-medicos-especialidad.png)

**Figura 9.** `GET /medicos?especialidad=Pediatria`: consulta filtrada por especialidad. Responde **200** solo con Carlos Rodríguez.

![Figura 10](docs/capturas/12-post-medico-201.png)

**Figura 10.** `POST /medicos`: registro de la médica Sofía Díaz. Responde **201 Created** con el id 4.

![Figura 11a](docs/capturas/13-put-medico-1.png)

![Figura 11b](docs/capturas/14-put-medico-2.png)

**Figura 11.** `PUT /medicos/4`: actualización del consultorio a C-305. Responde **200**.

### 4.4 Citas

![Figura 12](docs/capturas/15-get-citas.png)

**Figura 12.** `GET /citas`: consulta de todas las citas. Cada cita incluye los datos completos del paciente y del médico (relaciones `@ManyToOne`).

![Figura 13](docs/capturas/16-post-cita-duplicada-409.png)

**Figura 13.** `POST /citas` para el médico 1 el 2026-12-22 a las 09:00, horario que ya está ocupado. Responde **409 Conflict**: "El médico ya tiene una cita programada el 2026-12-22 a las 09:00". **Esta regla de negocio resuelve la duplicidad de citas, uno de los problemas del caso.**

![Figura 14](docs/capturas/17-post-cita-fecha-pasada-400.png)

**Figura 14.** `POST /citas` con fecha 2020-01-01. Responde **400**: "La fecha no puede ser anterior a hoy".

![Figura 15](docs/capturas/18-get-cita-por-id.png)

**Figura 15.** `GET /citas/3`: consulta de una cita por id. Estado **PROGRAMADA**.

![Figura 16](docs/capturas/19-get-agenda-medico.png)

**Figura 16.** `GET /citas/medico/1`: agenda de la médica Laura Gómez, ordenada por fecha y hora. Responde a la necesidad del médico de *visualizar agenda*.

![Figura 17](docs/capturas/20-patch-atender-cita.png)

**Figura 17.** `PATCH /citas/1/atender`: el médico marca la cita como atendida. El estado cambia a **ATENDIDA**.

![Figura 18](docs/capturas/21-delete-cancelar-cita.png)

**Figura 18.** `DELETE /citas/3`: cancelación de la cita. El registro **no se borra**; su estado cambia a **CANCELADA**, así se conserva el historial del paciente. **Esto resuelve la pérdida de información y la dificultad para consultar historiales.**

![Figura 19](docs/capturas/22-delete-cita-ya-cancelada-409.png)

**Figura 19.** `DELETE /citas/3` sobre una cita ya cancelada. Responde **409**: "La cita 3 no se puede modificar porque está CANCELADA".

### 4.5 Eliminación

![Figura 20](docs/capturas/23-delete-paciente-con-citas-409.png)

**Figura 20.** `DELETE /pacientes/1` sobre un paciente con citas. Responde **409**: "No se puede eliminar el paciente porque tiene citas registradas". Se protege el historial.

![Figura 21](docs/capturas/24-delete-medico-204.png)

**Figura 21.** `DELETE /medicos/4` sobre una médica sin citas. Responde **204 No Content**: el registro se eliminó.

![Figura 22](docs/capturas/25-delete-medico-eliminado-404.png)

**Figura 22.** Al intentar eliminar de nuevo `DELETE /medicos/4`, responde **404**: "No existe el médico con id 4", lo que confirma que el registro ya no existe.

### 4.6 Base de datos H2

![Figura 23](docs/capturas/26-h2-login.png)

**Figura 23.** Consola H2 en Render (`/h2-console`): conexión con la URL `jdbc:h2:mem:sursalud`, usuario `sa` y sin contraseña.

![Figura 24](docs/capturas/27-h2-tablas.png)

**Figura 24.** Tablas `CITAS`, `MEDICOS` y `PACIENTES` creadas automáticamente por Hibernate a partir de las entidades JPA.

![Figura 25](docs/capturas/28-h2-select-pacientes.png)

**Figura 25.** `SELECT * FROM PACIENTES`: aparece el paciente Pedro Ruiz creado por la API, con el teléfono actualizado por el `PUT`.

![Figura 26](docs/capturas/29-h2-select-citas.png)

**Figura 26.** `SELECT * FROM CITAS`: las citas con sus tres estados posibles (ATENDIDA, PROGRAMADA y CANCELADA). Las llaves foráneas `MEDICO_ID` y `PACIENTE_ID` relacionan las tablas.

![Figura 27](docs/capturas/30-h2-join-agenda.png)

**Figura 27.** Consulta con `JOIN` entre las tres tablas: agenda con el nombre del paciente y del médico de cada cita.

### 4.7 Pruebas manuales en local (resultados reales)

Antes del despliegue se probó la API ejecutando el JAR en local con `curl`:

| # | Petición | Resultado esperado | Resultado obtenido |
|---|---|---|---|
| 1 | `GET /pacientes` | Lista de pacientes iniciales | 200 – 2 pacientes ✅ |
| 2 | `POST /pacientes` (Pedro Ruiz) | Paciente creado con id | 201 – id 3 ✅ |
| 3 | `GET /medicos?especialidad=pediatria` | Médicos de pediatría | 200 – Carlos Rodríguez ✅ |
| 4 | `POST /citas` (paciente 3, médico 1) | Cita PROGRAMADA | 201 – estado PROGRAMADA ✅ |
| 5 | `POST /citas` mismo médico, fecha y hora | Rechazo por duplicidad | 409 – "El médico ya tiene una cita programada…" ✅ |
| 6 | `POST /citas` con fecha 2020-01-01 | Error de validación | 400 – "La fecha no puede ser anterior a hoy" ✅ |
| 7 | `GET /citas/medico/1` | Agenda ordenada por fecha | 200 – 2 citas ✅ |
| 8 | `DELETE /citas/3` | Cita cancelada | 200 – estado CANCELADA ✅ |
| 9 | `DELETE /pacientes/1` (tiene citas) | Rechazo | 409 – "No se puede eliminar el paciente…" ✅ |
| 10 | `GET /swagger-ui/index.html` | Swagger disponible | 200 ✅ |
| 11 | `GET /h2-console/` | Consola H2 disponible | 200 ✅ |

### 4.8 Pruebas automatizadas (JUnit 5 + MockMvc)
Se ejecutan con `mvn clean package` (o `mvn test`):

```
Tests run: 1, Failures: 0, Errors: 0 -- CitasMedicasApplicationTests
Tests run: 7, Failures: 0, Errors: 0 -- PacienteControllerTest
Tests run: 6, Failures: 0, Errors: 0 -- CitaServiceTest
```

| Clase | Qué prueba |
|---|---|
| `PacienteControllerTest` | CRUD completo por HTTP: listar (200), crear (201), datos inválidos (400), documento repetido (409), actualizar (200), no encontrado (404), eliminar (204). |
| `CitaServiceTest` | Crear cita, impedir duplicidad, cancelar y liberar el horario, no cancelar dos veces, paciente inexistente y no eliminar un paciente con citas. |

---

## 5. Archivo .JAR

El JAR se genera con Maven:

```bash
mvn clean package
```

- `clean` borra la carpeta `target`.
- `package` compila, ejecuta las pruebas y empaqueta la aplicación con sus dependencias y un servidor Tomcat embebido.
- Resultado: **`target/citas-medicas.jar`** (≈ 58 MB).

Para ejecutarlo:
```bash
java -jar target/citas-medicas.jar
```

![Figura 28a](docs/capturas/31-jar-mvn-clean-package.png)

**Figura 28.** Ejecución de `mvn clean package`: Maven limpia la carpeta `target`, compila las 20 clases del proyecto y las 3 de prueba con Java 17 y ejecuta las pruebas.

![Figura 29](docs/capturas/32-jar-build-success.png)

**Figura 29.** Final de la construcción: **Tests run: 14, Failures: 0, Errors: 0**, se genera `target/citas-medicas.jar` (empaquetado por `spring-boot:repackage` con todas sus dependencias) y termina con **BUILD SUCCESS**.

---

## 6. Despliegue en Render

Render no ejecuta Java de forma nativa, así que se usa un **Dockerfile** de dos etapas. La primera genera el JAR con `mvn clean package` y la segunda lo ejecuta con Java 17:

```dockerfile
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/citas-medicas.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

La aplicación lee el puerto que asigna Render con `server.port=${PORT:8080}`.

### Pasos
1. Subir el proyecto a un repositorio de **GitHub**.
2. En https://dashboard.render.com → **New** → **Web Service**.
3. Conectar el repositorio de GitHub.
4. Configurar:
   - **Language / Runtime:** Docker
   - **Branch:** main
   - **Region:** Oregon (US West)
   - **Instance type:** Free (0.1 CPU, 512 MB RAM)
   - **Variable de entorno:** `JAVA_TOOL_OPTIONS` = `-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -XX:TieredStopAtLevel=1`. Ajusta la memoria y el arranque de Java a los recursos limitados del plan gratuito.
5. Pulsar **Deploy Web Service** y esperar a que el log muestre `Started CitasMedicasApplication`.
6. Abrir `https://citas-medicas-ujgy.onrender.com/swagger-ui.html` y probar los endpoints.

> **Nota:** en el plan gratuito Render apaga el servicio tras unos 15 minutos sin uso. La primera petición después puede tardar entre 30 y 60 segundos.

![Figura 30](docs/capturas/33-render-deploy-exitoso.png)

**Figura 30.** Despliegue en Render con estado **Deploy succeeded**. El log muestra que Render clona el repositorio de GitHub (`andresmorenoj/citas-medicas`, rama `main`) y construye la imagen a partir del `Dockerfile`.

Las figuras de la sección 4 muestran la aplicación funcionando en la URL pública https://citas-medicas-ujgy.onrender.com.

---

## 7. Documentación técnica: explicación del proceso

### 7.1 Flujo de una petición: crear una cita
1. El cliente envía `POST /citas` con `pacienteId`, `medicoId`, `fecha` y `hora` en JSON.
2. **`CitaController`** recibe la petición. `@Valid` valida el DTO `CitaRequest`; si hay errores, `ManejadorErrores` responde **400**.
3. **`CitaService.crear()`**:
   - busca el paciente y el médico (si no existen → **404**);
   - verifica que el médico y el paciente no tengan otra cita programada a esa hora (si la tienen → **409**);
   - crea la cita con estado `PROGRAMADA`.
4. **`CitaRepository.save()`** guarda la cita. Hibernate genera el `INSERT INTO citas ...`.
5. La cita creada vuelve por las capas y el controlador responde **201 Created** con el JSON.

### 7.2 Decisiones técnicas
| Decisión | Justificación |
|---|---|
| Spring Boot + Maven | Lo exige el caso. Configura el servidor automáticamente y genera un JAR ejecutable. |
| Arquitectura en capas | Separa responsabilidades: es más fácil de mantener, probar y extender. |
| H2 en memoria | La vista en clase. No requiere instalación y permite probar rápido. JPA permite cambiarla por MySQL solo con la configuración. |
| Cancelar = cambiar estado | Evita la pérdida de información y conserva el historial, que son problemas del caso. |
| Validación de horario | Ataca directamente la duplicidad de citas. |
| DTO para citas | El cliente envía solo ids y no objetos completos, y se valida la fecha. |
| Swagger | Documenta la API y sirve como evidencia de consumo. |
| Docker en Render | Render necesita Docker para ejecutar aplicaciones Java. |

### 7.3 Cómo ejecutar el proyecto desde cero
```bash
# 1. Requisitos: Java 17 y Maven
java -version
mvn -v

# 2. Compilar, probar y empaquetar
cd citas-medicas
mvn clean package

# 3. Ejecutar
java -jar target/citas-medicas.jar

# 4. Abrir en el navegador
#    http://localhost:8080/swagger-ui.html
#    http://localhost:8080/h2-console
```

### 7.4 Conclusiones
- Se construyó una API REST que cubre las necesidades de pacientes, médicos y administración de la Clínica Sur Salud – Soacha, Cundinamarca.
- La arquitectura MVC en capas separa claramente las responsabilidades de Controller, Service, Repository y Model.
- JPA/Hibernate permitió implementar el CRUD completo sin escribir SQL manualmente.
- Las reglas de negocio resuelven los problemas originales: duplicidad de citas, pérdida de información e historiales.
- La aplicación se empaquetó como JAR y se desplegó en la nube con Render.
