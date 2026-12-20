# PlanBe Backend

Backend de **PlanBe**, una plataforma para crear, descubrir y unirse a quedadas entre personas y grupos.

[![Open Issues](https://img.shields.io/github/issues-raw/UdL-EPS-SoftArch/PlanBeBackend?logo=github)](https://github.com/UdL-EPS-SoftArch/PlanBeBackend/issues)
[![CI/CD](https://github.com/UdL-EPS-SoftArch/PlanBeBackend/actions/workflows/maven.yml/badge.svg)](https://github.com/UdL-EPS-SoftArch/PlanBeBackend/actions/workflows/maven.yml)

## Visión
PlanBe propone un backend REST (HAL) para gestionar planes sociales con reglas de visibilidad, participación, moderación y recomendaciones personalizadas, siguiendo un enfoque SDD (Spec-Driven Development) con Cucumber.

## Actores del sistema
- **Anónimo**: registro y consulta de quedadas públicas.
- **Usuario**: gestiona perfil, crea quedadas, participa, invita, comenta y valora.
- **Miembro/Admin de grupo**: administra grupos y su participación en quedadas.
- **Admin de plataforma (`ROLE_ADMIN`)**: moderación y gestión avanzada (intereses, reportes, bloqueos).

## Funcionalidades principales
- **Usuarios y perfiles**: registro/login, perfil, privacidad de datos personales, intereses.
- **Quedadas**: CRUD, visibilidad (pública, privada o de grupo), estado, capacidad, categoría, etiquetas y validaciones.
- **Participación e invitaciones**: unirse, invitaciones, lista de espera y transiciones de estado.
- **Grupos**: creación/gestión de grupos, membresías con roles y quedadas de grupo gestionadas por sus administradores.
- **Comentarios**: comentarios sobre quedadas con control de acceso.
- **Valoraciones**: reseñas de participantes sobre quedadas finalizadas.
- **Notificaciones**: bandeja de notificaciones y marcado como leídas.
- **Recomendaciones**: quedadas públicas y abiertas de la ciudad del usuario que coinciden con sus intereses (por etiqueta o categoría).
- **Moderación**: bloqueos entre usuarios y reportes con flujo de revisión.
- **Quedadas recurrentes**: recurrencia semanal, quincenal o mensual con fecha de fin opcional; al finalizar una ocurrencia se genera la siguiente.
- **Chat de quedada**: mensajes entre participantes confirmados, vía REST (`/chatMessages`) y en tiempo real por WebSocket/STOMP.
- **Catálogos editables**: categorías, estados y tipos de notificación son tablas de catálogo que se pueden ampliar en tiempo de ejecución sin recompilar.

## Arquitectura y stack
- **Java 21**
- **Spring Boot**
- **Spring Data JPA**
- **Spring Data REST + HAL Explorer**
- **Spring WebSocket (STOMP)** para el chat en tiempo real
- **Spring Security (Basic Auth) + BCrypt**
- **Bean Validation**
- **H2 / PostgreSQL**
- **Cucumber + JUnit Platform**

## Restricciones arquitectónicas del proyecto
- Exposición REST mediante repositorios `@RepositoryRestResource`; las consultas internas llevan `@RestResource(exported = false)`.
- Reglas de ciclo de vida y seguridad de dominio en handlers `@RepositoryEventHandler`.
- Autorización a nivel de fila con SpEL en consultas `@Query`.
- Endpoint auxiliar de identidad autenticada: `GET /identity`.
- Los conceptos de negocio volátiles son **tablas de catálogo** (`CatalogEntity`) en lugar de enums de Java; solo los valores estructurales (`Gender`, `Visibility`, `Recurrence`, `GroupRole`) siguen siendo enums.

## Modelo de dominio (resumen)
El modelo completo, con campos, catálogos y enumerados, está en [`EntitiesModel.puml`](EntitiesModel.puml). Las entidades extienden `UriEntity` (`domain/entities`).

### Catálogos
`Category`, `MeetupStatus`, `ParticipationStatus`, `InvitationStatus`, `MembershipStatus`, `NotificationType` y `ReportStatus` (en `domain/enums`) extienden `CatalogEntity`: son tablas cuyo identificador es el antiguo nombre del enum. Las entidades los referencian con una clave foránea, pero en JSON se siguen enviando y recibiendo como texto (`"status": "OPEN"`, `"category": "SPORTS"`). `DBInitialization` crea los valores iniciales:

| Catálogo | Valores iniciales | Campos adicionales |
|---|---|---|
| `Category` | TECHNOLOGY, SPORTS, ARTS, CULTURE, EDUCATION, HEALTH, OTHER | `description`, `color` |
| `MeetupStatus` | DRAFT, OPEN, FULL, CANCELLED, FINISHED | `description`, `color`, `allowsComments` |
| `ParticipationStatus` | CONFIRMED, WAITING, CANCELLED | `description`, `expirationDays` |
| `InvitationStatus` | PENDING, ACCEPTED, DECLINED | `description`, `expirationDays` |
| `MembershipStatus` | PENDING, ACTIVE | `description`, `expirationDays` |
| `NotificationType` | INVITATION, MEETUP_CANCELLED, MEETUP_UPDATED, SPOT_FREED, GROUP_REQUEST | `description`, `icon` |
| `ReportStatus` | OPEN, RESOLVED, DISMISSED | `description`, `color` |

```mermaid
classDiagram
    class User
    class Interest
    class Meetup
    class Location
    class Participation
    class Invitation
    class Group
    class Membership
    class Comment
    class Review
    class Notification
    class Block
    class Report
    class ChatMessage
    class Category
    class MeetupStatus

    User "*" -- "*" Interest : interests
    Meetup "*" -- "*" Interest : tags
    Meetup *-- Location
    Meetup "*" --> "0..1" Category : category
    Meetup "*" --> "1" MeetupStatus : status
    Interest "*" --> "0..1" Category : category
    Meetup "*" --> "1" User : organizer
    Meetup "*" --> "0..1" Group : group
    Meetup "0..1" --> "0..1" Meetup : previousOccurrence

    Participation "*" --> "1" Meetup
    Participation "*" --> "1" User : participant
    Invitation "*" --> "1" Meetup
    Invitation "*" --> "1" User : invitee
    Invitation "*" --> "1" User : invitedBy

    Group "*" --> "1" User : ownedBy
    Membership "*" --> "1" Group
    Membership "*" --> "1" User : member

    Comment "*" --> "1" Meetup
    Comment "*" --> "1" User : author
    Review "*" --> "1" Meetup
    Review "*" --> "1" User : reviewer
    ChatMessage "*" --> "1" Meetup
    ChatMessage "*" --> "1" User : sender

    Notification "*" --> "1" User : recipient
    Block "*" --> "1" User : blocker
    Block "*" --> "1" User : blocked
    Report "*" --> "1" User : reporter
```

## Endpoints principales
### Recursos
`/users`, `/interests`, `/meetups`, `/participations`, `/invitations`, `/groups`, `/memberships`, `/comments`, `/reviews`, `/chatMessages`, `/notifications`, `/blocks`, `/reports` y `/identity`.

Catálogos: `/categories`, `/meetupStatuses`, `/participationStatuses`, `/invitationStatuses`, `/membershipStatuses`, `/notificationTypes` y `/reportStatuses`.

Chat en tiempo real: endpoint STOMP `/ws`; se envía a `/app/meetups/{id}/chat` y se recibe en `/topic/meetups/{id}/chat`.

### Búsquedas disponibles (Spring Data REST)
- `/users/search/findByText` (por usuario o nombre visible, sin distinguir mayúsculas; paginada y sin los usuarios que ha bloqueado quien busca)
- `/users/search/findByIdContaining`
- `/interests/search/findByName`
- `/interests/search/findByNameContainingIgnoreCase`
- `/meetups/search/findVisibleMeetups`
- `/meetups/search/findByCategoryAndVisibility`
- `/meetups/search/findByCityAndVisibility`
- `/meetups/search/findByStartDateAfterAndVisibility`
- `/meetups/search/findByOrganizerAndVisibility`
- `/meetups/search/recommended`
- `/participations/search/findMyParticipations`
- `/participations/search/findByParticipantIdAndMeetupId`
- `/groups/search/findByOwnedBy`
- `/groups/search/findByName`
- `/memberships/search/findByGroupId`
- `/notifications/search/findUnread`
- `/reports/search/findByStatus`
- `/reviews/search/findByReviewerIdAndMeetupId`
- `/reviews/search/findByMeetupId`
- `/reviews/search/findAverageRatingByOrganizer`
- `/chatMessages/search/findByMeetupId`

Las búsquedas aplican el mismo filtro de filas que el listado de su recurso.

## Reglas de acceso
- **Sin autenticación**: registro (`POST /users`), lectura de intereses y de catálogos, y listados/búsquedas de quedadas, grupos y valoraciones, filtrados a lo que es público.
- **Usuario autenticado**: cualquier escritura (`POST`/`PUT`/`PATCH`/`DELETE`), los recursos individuales (`/x/{id}`) y sus asociaciones (`/x/{id}/y`), usuarios, participaciones, invitaciones, notificaciones, bloqueos, reportes y recomendaciones.
- **Filtro por filas**: cada repositorio limita lo que ve el usuario (p. ej. una quedada privada solo la ven su organizador, sus invitados y participantes, los miembros activos de su grupo y un ADMIN; una participación, su participante, el organizador, los gestores del grupo de la quedada y un ADMIN; las valoraciones siguen la visibilidad de su quedada). Las asociaciones que apuntan a una quedada (`/invitations/{id}/meetup`, `/participations/{id}/meetup`, `/comments/{id}/meetup`, `/reviews/{id}/meetup`, `/chatMessages/{id}/meetup`, `/meetups/{id}/previousOccurrence`) aplican la misma visibilidad que `GET /meetups/{id}`.
- **Solo `ROLE_ADMIN`**: crear, modificar y borrar intereses y valores de los catálogos; resolver, modificar y borrar reportes.

Referencia funcional completa y objetivo de endpoints: [`docs/PLAN.md`](docs/PLAN.md).

## Datos iniciales
`DBInitialization` crea al arrancar, sin duplicar lo que ya exista:
- Los valores de los catálogos (ver [Catálogos](#catálogos)).
- Un catálogo de intereses con al menos uno por categoría (Running, Senderismo, Fútbol, Programación, Videojuegos, Fotografía, Pintura, Cine, Teatro, Música en directo, Idiomas, Club de lectura, Yoga, Meditación, Voluntariado).
- El usuario `demo` (contraseña `Azqw4321`).
- Solo en los perfiles `dev`, `test` y `render`: el usuario ADMIN `admin` (contraseña `default-password`: `password` por defecto y la variable `DEFAULT_PASSWORD` en `render`) para gestionar intereses y probar los flujos de administración. En el perfil `test` también el usuario `test`.

## Requisitos y ejecución con Maven
### Requisitos
- JDK **21**
- Maven 3.9+

### Comandos
- Ejecutar aplicación (perfil por defecto):
  - `mvn spring-boot:run`
- Ejecutar aplicación en desarrollo (crea el ADMIN `admin`):
  - `mvn spring-boot:run -Dspring-boot.run.profiles=dev`
- Ejecutar aplicación con PostgreSQL (`DATABASE_URL` + perfil `postgres`):
  - `mvn spring-boot:run -Dspring-boot.run.profiles=postgres`
- Ejecutar tests:
  - `mvn test`
- Ejecutar suite BDD Cucumber:
  - `mvn test -Dtest=CucumberTest`

## Ejecución con Docker
La imagen compila el proyecto con Maven y Java 21 durante el build:

```bash
docker build -t planbe-backend .
docker run --rm -p 8080:8080 planbe-backend
```

La aplicación queda disponible en `http://localhost:8080`. Se pueden pasar variables de entorno de Spring al contenedor, por ejemplo `SPRING_PROFILES_ACTIVE`. Para desarrollo con el frontend, arrancar con el perfil `dev` para tener el ADMIN `admin`:

```bash
docker run --rm -p 8080:8080 -e SPRING_PROFILES_ACTIVE=dev planbe-backend
```

## Despliegue en Render
[`render.yaml`](render.yaml) define el servicio, que usa la imagen Docker y el perfil `render` con una base de datos PostgreSQL externa. Variables de entorno:

| Variable | Contenido |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<host>/<db>?sslmode=require` |
| `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | Credenciales de la base de datos |
| `ALLOWED_ORIGINS` | URL del frontend (CORS) |
| `DEFAULT_PASSWORD` | Contraseña del ADMIN `admin` que se crea en el primer arranque; usar una propia y no la del fichero |

## Roadmap SDD (basado en `docs/PLAN.md`)
| Iteración | Objetivo | Estado en repositorio |
|---|---|---|
| 0 | Registro/login base | Implementado |
| 1 | Perfil e intereses | Implementado |
| 2 | Gestión de quedadas | Implementado |
| 3 | Participación y aforo/lista de espera | Implementado |
| 4 | Invitaciones | Implementado |
| 5 | Grupos y membresías | Implementado |
| 6 | Comentarios | Implementado |
| 7 | Valoraciones | Implementado |
| 8 | Notificaciones | Implementado |
| 9 | Recomendaciones | Implementado |
| 10 | Moderación (bloqueos/reportes) | Implementado |
| 11 | Recurrencia de quedadas | Implementado |
| 12 | Chat de quedada (REST y WebSocket) | Implementado |
| 13 | Correcciones del feedback (seguridad, tests, documentación) y catálogos | Implementado |

## Documentación relacionada
- Plan funcional y roadmap: [`docs/PLAN.md`](docs/PLAN.md)
- Modelo de entidades (PlantUML): [`EntitiesModel.puml`](EntitiesModel.puml)
- Flujo de desarrollo asistido por IA: [`AI_DEVELOPMENT_GUIDE.md`](AI_DEVELOPMENT_GUIDE.md)
- Convenciones del repositorio: [`CONVENTIONS.md`](CONVENTIONS.md)
- Guía de agentes: [`AGENTS.md`](AGENTS.md)
- Ayuda adicional: [`HELP.md`](HELP.md)
- Licencia: [`LICENSE`](LICENSE)
