# Frugo Backend

REST API backend pro Frugo Backoffice. Zajišťuje autentizaci, oprávnění, doménovou logiku skladu a objednávek, práci s PostgreSQL a generování PDF dokumentů.

## Technologie

- Java 17 a Spring Boot 4
- Spring Web, Spring Data JPA a Spring Security
- PostgreSQL 17
- JWT a BCrypt
- Flyway (v lokálních `dev` a `prod` profilech vypnutý; schéma se nastavuje SQL soubory)
- Maven Wrapper

## Požadavky

- Java 17 nebo novější
- Docker Desktop s Docker Compose
- PostgreSQL port 5432 dostupný lokálně

## První spuštění databáze

Z kořenové složky repozitáře spusťte PostgreSQL:

```powershell
docker compose up -d postgres
```

Při prvním spuštění nebo po vytvoření prázdné databáze `frugo` nahrajte schéma a seed:

```powershell
docker cp .\database\01_schema.sql frugo-postgres:/tmp/01_schema.sql
docker exec frugo-postgres psql -U frugo -d frugo -v ON_ERROR_STOP=1 -f /tmp/01_schema.sql

docker cp .\database\02_seed.sql frugo-postgres:/tmp/02_seed.sql
docker exec frugo-postgres psql -U frugo -d frugo -v ON_ERROR_STOP=1 -f /tmp/02_seed.sql
```

Skripty vytvářejí strukturu a výchozí data. Nespouštějte je znovu nad databází, která už obsahuje tabulky nebo seed data.

Seed vytvoří také výchozí účet s přihlašovacími údaji **GOD / password**. Jde o systémový účet se všemi oprávněními. Platí pro něj speciální pravidla, která mají zajistit, že v systému vždy zůstane alespoň jeden účet se všemi právy. Výchozí heslo po prvním přihlášení změňte.

## Vývojová a produkční-like databáze

- Profil `dev` používá databázi `frugo`.
- Profil `prod` používá samostatnou databázi `frugo_prod`.
- Oba profily mají v lokální konfiguraci vypnutý Flyway; změny schématu se aplikují přes SQL skripty.
- V IntelliJ IDEA lze přepínat mezi konfiguracemi `FrugoBe - DEV` a `FrugoBe - PROD`.
- Bez explicitního profilu je výchozí `dev`.

Pro novou databázi `frugo_prod` vytvořte databázi v PostgreSQL a jednorázově na ni aplikujte oba SQL soubory stejně jako výše, pouze s `-d frugo_prod`.

Lokální `prod` profil je určen pro oddělené ověření dat. Skutečné nasazení musí používat vlastní databázový server, přihlašovací údaje a bezpečně spravované tajné hodnoty.

## Spuštění backendu

V IntelliJ IDEA spusťte konfiguraci `FrugoBe - DEV` nebo `FrugoBe - PROD`. Případně lze vývojový profil spustit ve Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Backend standardně naslouchá na `http://localhost:8080`. Před použitím FE nastavte `VITE_API_URL=http://localhost:8080`.

## Hlavní oblasti API

- `/api/auth` – přihlášení a změna hesla
- `/api/admin` – správa skladu, katalogu, zákazníků, dodavatelů, zaměstnanců, objednávek, zásilek, oprávnění a event logů
- `/api/shop` – vybrané zákaznické funkce

Endpointy jsou zabezpečeny JWT a oprávněními. Přístupová pravidla jsou uplatněna v backendu; frontendové skrytí obrazovky samo o sobě zabezpečení nenahrazuje.

## Databázové soubory

- `database/01_schema.sql` – tabulky, vazby a indexy
- `database/02_seed.sql` – výchozí číselníky, GOD účet, moduly, oprávnění, role a event log definice
- `src/main/resources/db/migration` – historické Flyway migrace

Další informace jsou v [přehledu backendu](PROJECT_OVERVIEW.md). Frontend má vlastní README a technickou dokumentaci ve svém repozitáři.

Podrobný popis celého systému ve stavu FRUGO 1.0 je v [projektové dokumentaci](docs/FRUGO_1.0_Project_Documentation.pdf); editovatelný zdroj je v [Markdownu](docs/FRUGO_1.0_Project_Documentation.md).
