# CyFeed

CyFeed is a campus social and event app built for Iowa State students. Students can discover events, follow student organizations, RSVP, build a personal schedule, join discussion groups, and chat in real time.

Built as a team project for COMS 3090 at Iowa State University. Backend development by Syed Ahmed Hussain: data models, REST APIs for event management, and the real time features.

## What it does

* Event feed with RSVPs and personal schedules
* Student organizations with member roles
* Discussion groups and posts
* Real time chat and notifications over WebSockets
* Add to Google Calendar links for events
* Automatic email reminders before events start
* OpenAPI documentation for the REST API

## Tech stack

* Backend: Java 17, Spring Boot 3.4, Spring Data JPA, WebSockets, MySQL in production and H2 for tests
* Frontend: Android app (Java, Gradle)
* Tooling: Maven, Docker, JaCoCo, JUnit and REST Assured system tests

## Run it

The fastest route is Docker, which starts MySQL and the backend together:

```
docker compose up
```

Or run the backend directly:

```
cd Backend
./mvnw spring-boot:run
```

The API listens on http://localhost:8080 and the OpenAPI docs are served from the same port. Database and mail settings are read from environment variables; see `Backend/src/main/resources/application.properties` for the full list.

## Project layout

* `Backend/` Spring Boot REST API, WebSocket chat, and email workers
* `Frontend/` Android app
* `Documents/` Design document, API documentation, and screen sketches
