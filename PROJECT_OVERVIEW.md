# Frugo backend – přehled projektu

## Účel

Spring Boot REST API pro interní backoffice Frugo a vybrané zákaznické funkce. Backend obsluhuje skladové zásoby, lokace a palety, objednávky a zásilky, nákupní objednávky a příjem, produkty, zákazníky, dodavatele, zaměstnance a řízení přístupu. Změny důležité pro provoz se evidují pohyby zásob, historií stavů a event logem.

## Technologie

- Java 17+, Spring Boot 4, Maven Wrapper
- Spring Web, Spring Data JPA, Spring Security
- PostgreSQL 17
- JWT a BCrypt
- Thymeleaf, OpenHTMLtoPDF a ZXing pro PDF a QR kódy

## Struktura

- `controller` – REST endpointy rozdělené na `admin`, `auth` a `shop`
- `service` – doménová logika, CRUD a skladové transakce
- `model` – JPA entity
- `repository` – přístup k PostgreSQL
- `dto` – API vstupy a výstupy
- `security` – autentizace JWT a zabezpečení
- `src/main/resources/templates` – HTML šablony PDF
- `database` – čisté vstupní skripty `01_schema.sql` a `02_seed.sql`
- `src/main/resources/db/migration` – historické Flyway migrace

## Databáze

Lokální PostgreSQL 17 spouští `compose.yaml`. Profil `dev` se připojuje k `frugo`, profil `prod` k `frugo_prod`. V těchto profilech je Flyway vypnutý a schéma se vytváří/aktualizuje řízenými SQL soubory. Hibernate používá `ddl-auto=validate`, tedy ověřuje kompatibilitu entit se schématem. Profil `test` má vlastní konfiguraci.

Podrobné příkazy pro vytvoření databáze a spuštění jsou v [README.md](README.md).

## API a zabezpečení

- `POST /api/auth/login` vydá JWT spolu s rolemi a oprávněními.
- `/api/admin/**` obsluhuje backoffice; `/api/shop/**` poskytuje vybrané zákaznické funkce.
- Požadavky jsou zabezpečeny JWT a backendovými oprávněními. CORS pro lokální frontend povoluje `http://localhost:5173`.

## Testování

Backend obsahuje Spring Boot testy. Spustit lze `./mvnw test` (ve Windows `mvnw.cmd test`). Tento přehled popisuje strukturu zdrojů; sestavení ani testy nebyly při jeho aktualizaci spuštěny.
