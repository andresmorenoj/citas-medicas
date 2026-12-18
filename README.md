# Sistema de gestión de citas médicas
**Clínica Sur Salud – Soacha, Cundinamarca**

**Autor:** Andres Felipe Moreno Jimenez

API REST desarrollada con **Spring Boot**, arquitectura **MVC / en capas**, persistencia con **JPA/Hibernate** y base de datos **H2**.

## Requisitos
- Java 17
- Maven 3.9+

## Ejecución local
```bash
mvn clean package          # compila, ejecuta las pruebas y genera target/citas-medicas.jar
java -jar target/citas-medicas.jar
```

| Recurso | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Consola H2 | http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:sursalud`, usuario `sa`, sin contraseña) |

## Endpoints principales
| Método | Ruta | Descripción |
|---|---|---|
| GET | /pacientes | Consultar pacientes |
| POST | /pacientes | Crear paciente |
| GET | /medicos | Consultar médicos |
| POST | /citas | Crear cita |
| DELETE | /citas/{id} | Cancelar cita |

La lista completa está en [DOCUMENTACION_TECNICA.md](DOCUMENTACION_TECNICA.md) y en Swagger.

## Despliegue
Se despliega en **Render** usando el `Dockerfile` incluido.

- **Aplicación:** https://citas-medicas-ujgy.onrender.com
- **Swagger:** https://citas-medicas-ujgy.onrender.com/swagger-ui.html

 Ver la sección 6 de la documentación técnica.
