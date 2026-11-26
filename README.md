# AratKain Backend

**AratKain Backend** is the server-side application of the AratKain web platform - a cafe and restaurant navigator. It serves the cafe and restaurant catalogue through a RESTful API.

## Project Description

This backend is built with **Java Spring Boot** and provides the API that powers the AratKain frontend. It serves restaurant/cafe data. Authentication is owned by **Supabase** and happens in the clients, not here.

> **State machines:** the API's failure taxonomy (one exception → one HTTP
> status → one error code → one JSON body shape) and the establishment
> listing order are documented in
> [`../STATE-MACHINES.md`](../STATE-MACHINES.md). The definitions live in
> `src/main/java/com/aratkain/exception/` and
> `src/main/java/com/aratkain/service/EstablishmentTypes.java`.

## Features

- Public API (CORS configured for the web and Android clients); no login required
- Browse the catalogue and search real OpenStreetMap places by name
- Look up places by type and find nearby places by coordinates
- Health probe, consistent error bodies, and request validation

## Technologies Used

- **Java**
- **Spring Boot**
- **Spring Security** (configured for the public API)
- **Maven**
- **REST API**
- **OpenStreetMap Overpass API** (free place search)

## Place search

`GET /api/establishments/search?q=coffee` queries the public OpenStreetMap
Overpass API — no key or billing. Optional `lat` and `lng` parameters narrow
the query to `PLACES_OVERPASS_RADIUS_KM` around the user (default 10 km).

Returned places are stored in the local catalogue keyed by OSM id, so they get
normal establishment ids and can be saved as favorites. Repeat searches reuse
the same rows. If Overpass is unavailable, the endpoint falls back to a name
search over the local catalogue.

Before deploying this backend:

1. Run `sql/migrations/003_establishments_osm_id.sql` in the Supabase SQL Editor.
2. Optionally set `PLACES_OVERPASS_ENABLED=false` to use only the local
   catalogue, or override `PLACES_OVERPASS_URL`, `PLACES_OVERPASS_FALLBACK_URL`,
   `PLACES_OVERPASS_RADIUS_KM`, `PLACES_OVERPASS_MAX_RESULTS` and
   `PLACES_OVERPASS_TIMEOUT_SECONDS`.

Clients must keep the "© OpenStreetMap contributors" attribution visible on
maps that show these places.

## Project Structure

aratkain-backend/
│
├── src/
│   ├── main/
│   │   ├── java/com/aratkain/
│   │   │   ├── config/         # Security configuration
│   │   │   ├── controller/     # REST controllers
│   │   │   ├── dto/            # Data Transfer Objects
│   │   │   ├── entity/         # Database entities
│   │   │   ├── exception/      # Exception handling
│   │   │   ├── repository/     # Data repositories
│   │   │   └── service/        # Business logic
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│
├── pom.xml
└── README.md

## Installation and Setup

### 1. Prerequisites

- Java 17+
- Maven 3.8+

### 2. Clone the repository

```bash
git clone https://github.com/Mikol-0519/AratKain-Backend.git
cd AratKain-Backend
```

### 3. Configure application properties

Edit `src/main/resources/application.properties` with your database settings:

```properties
spring.datasource.url=your_database_url
spring.datasource.username=your_username
spring.datasource.password=your_password
```

### 4. Build and Run

```bash
mvn clean install
mvn spring-boot:run
```

The server will start at `http://localhost:8080`.

## API Modules

- **Health Module** - Liveness probe at `/api/auth/health`
- **Establishment Module** - Cafe and restaurant data, including live place search

## Purpose of the Project

This backend was developed as part of an academic requirement, demonstrating the use of Java Spring Boot to build a secure and scalable REST API for a location-based restaurant discovery system.

## Developers

Developed by students of the Bachelor of Science in Information Technology (BSIT).

## License

This project is for educational purposes only.
