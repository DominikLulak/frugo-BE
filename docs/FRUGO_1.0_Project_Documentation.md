# FRUGO 1.0 - projektová dokumentace

**Typ dokumentu:** technický a funkční popis projektu  
**Verze systému:** FRUGO 1.0  
**Stav dokumentace:** zpracováno podle aktuálního zdrojového kódu obou repozitářů  
**Datum:** 5. prosince 2026  
**Jazyk:** čeština

---

## 1. Shrnutí projektu

FRUGO je skladový a objednávkový systém, který propojuje evidenci produktů a zásob s příjmem z nákupních objednávek, zákaznickými objednávkami a expedicí. Systém se skládá ze samostatného backendového REST API a webového Backoffice rozhraní. Backend zpracovává obchodní pravidla, přístupová oprávnění a databázové transakce. Frontend poskytuje zaměstnancům přehledy a pracovní obrazovky pro obsluhu těchto procesů.

FRUGO 1.0 představuje první funkční verzi hlavního toku materiálu. Umožňuje připravit nákupní objednávku, přijmout zboží do evidence, spravovat skladové položky a pozice, vytvořit zákaznickou objednávku, rezervovat dostupné zásoby, objednávku vyskladnit na palety, palety zabalit a při nakládce je převést na koncovou lokaci. Systém u důležitých operací zaznamenává skladové pohyby, historii stavů a události.

Označení FRUGO 1.0 popisuje aktuální milník projektu. Neznamená nasazení do veřejného produkčního prostředí ani dokončení všech budoucích způsobů práce se zbožím. Například speciální objednávky vybírající konkrétní ETI pro zlevněný prodej nebo mošt jsou mimo tento rozsah.

## 2. Cíl a rozsah verze 1.0

### 2.1 Cíle

- Zajistit evidenci skladu a produktů jako základu pro každodenní provoz.
- Propojit objednávky a zásilky se skutečnými skladovými položkami a fyzickými paletami.
- Vést pracovníka hlavními kroky příjmu, vyskladnění, balení a nakládky.
- Omezit souběžné zpracování stejné objednávky nebo zásilky více pracovníky.
- Zaznamenávat průběh a výsledek důležitých změn pro dohledatelnost.
- Oddělit přístup podle rolí a oprávnění.
- Umožnit lokálně spustit aplikaci nad oddělenými vývojovou a produkčně podobnou databází.

### 2.2 Rozsah

FRUGO 1.0 obsahuje:

1. Přihlášení zaměstnanců a autorizaci podle RBAC.
2. Administraci zaměstnanců, zákazníků, dodavatelů, produktů, skladů a číselníků.
3. Evidenci skladových položek podle ETI, množství, obalu, původu, expirace a lokace.
4. Nákupní objednávky a příjem přijatého materiálu.
5. Zákaznické objednávky a automatickou alokaci skladových položek.
6. Vyskladnění objednávky na jednu nebo více palet.
7. Přípravu zásilky potvrzováním zabalení jednotlivých palet.
8. Nakládku zásilky přesunem palet na terminálovou lokaci.
9. Historii stavů objednávek, nákupních objednávek, skladových pohybů a Event Log.
10. PDF dokumenty pro objednávky, zásilky a QR štítky lokací, skladových položek a palet.

### 2.3 Mimo rozsah

- Výběr konkrétních ETI pro speciální nebo cenově zvýhodněné objednávky.
- Další důvody výdeje zboží mimo zákaznické objednávky.
- Napojení na skutečné Zebra tiskárny, PDA nebo externí skladovou technologii.
- Veřejné produkční nasazení a provozní infrastruktura mimo lokální Docker databázi.
- Automatizované E2E scénáře provádějící celý skladový tok proti skutečnému backendu a databázi. Současné FE E2E testy používají řízené odpovědi API.

## 3. Vývoj projektu po fázích

Starší dokumentace zaznamenává vývojové milníky. Některé původní popisy označují budoucí záměr, který je už ve FRUGO 1.0 hotový; jiné dobové technologické předpoklady byly později změněny.

| Etapa | Hlavní výsledek | Význam pro FRUGO 1.0 |
|---|---|---|
| Fáze 2 | Přechod z jednoduchého/H2 základu na relační PostgreSQL model, vznik hlavních entit, JWT přihlášení a základ RBAC. | Založila datový model pro sklad, objednávky, zaměstnance a přístupová práva. |
| Fáze 3 | Backoffice pohledy, tabulky, filtry, detaily a navigace nad REST API. | Vytvořila uživatelské rozhraní pro kontrolu dat a jejich vztahů. |
| Fáze 4 | CRUD správa, reference, oprávnění, historie, auditní události a příprava transakčních částí. | Doplnila správu dat a oprávnění potřebná pro provoz. |
| FRUGO 1.0 | Hlavní skladový tok od příjmu po dokončení nakládky zásilky; dokumenty, testy a oddělení lokálních profilů databáze. | První verze, ve které je možné projít základní tok materiálu systémem. |

Aktuální backend používá PostgreSQL 17 a má oddělené `01_schema.sql` a `02_seed.sql`. Historické Flyway migrace zůstávají ve zdrojích, ale lokální profily `dev` a `prod` mají Flyway vypnutý. Dokumentace starších fází uvádějící například plán na MySQL, H2 nebo dřívější rozsah pouze prohlížecích obrazovek už nepopisuje aktuální implementaci.

## 4. Architektura systému

### 4.1 Celkový pohled

```text
Zaměstnanec
    |
    v
React Backoffice (stránky, komponenty, hooky)
    |
    v
REST API moduly (fetch + JWT)
    |
    v
Spring Boot Controllers
    |
    v
Services (pravidla, validace, transakce, audit)
    |
    v
Repositories / Spring Data JPA
    |
    v
PostgreSQL
```

Frontend nepřistupuje přímo k databázi. Data a změny procházejí backendem, který je autoritativním místem pro ověřování přístupů, stavů a pravidel materiálového toku.

### 4.2 Technologie

| Vrstva | Použité technologie |
|---|---|
| Backoffice frontend | React 19, TypeScript 6, Vite 8, React Router 7 |
| Uživatelské rozhraní | Bootstrap 5, Bootstrap Icons a vlastní CSS |
| FE testy | Vitest, React Testing Library, Playwright a Chromium |
| Backend | Java 17, Spring Boot 4, Spring Web, Spring Data JPA, Spring Security |
| Databáze | PostgreSQL 17; lokální běh přes Docker Compose |
| Přihlášení | JWT, BCrypt a bezstavová autentizace přes Bearer token |
| PDF a QR | Thymeleaf, OpenHTMLtoPDF a ZXing |
| Backend build | Maven Wrapper |

### 4.3 Backendové vrstvy

- **Controller** mapuje HTTP endpointy, vstupní DTO a požadovaná oprávnění.
- **Service** obsahuje obchodní pravidla, validace, souběžné nároky, transakční změny a koordinaci událostí.
- **Repository** provádí dotazy nad entitami; kritické skladové operace používají zámky databázových řádků.
- **Model** obsahuje JPA entity odpovídající relačnímu schématu.
- **DTO** tvoří kontrakt pro požadavky a odpovědi API; frontend nedostává ve všech případech přímo databázovou entitu.
- **Security** zpracovává JWT a vytváří Spring Security authority z oprávnění uživatele.

### 4.4 Frontendové vrstvy

- `pages` skládají jednotlivé obrazovky.
- `components` obsahují sdílené nebo doménové prvky UI, tabulky, formuláře a modály.
- `hooks` oddělují načítání dat, stav formulářů, validaci a logiku transakcí od JSX.
- `api` obsahuje volání backendu a společný klient, který přidává Bearer token a zpracovává JSON i blob odpovědi.
- `types` popisují požadavky a odpovědi REST API.
- `routes` přiřazují chráněným stránkám požadované oprávnění; stránky se načítají přes React lazy loading.

## 5. Funkční oblasti

### 5.1 Skladová struktura

Sklad je modelován hierarchií **Warehouse → Sector → Location**. Sektor má typ a pozice může nést souřadnice uličky, regálu, úrovně a pozice. Lokace obsahuje dvě provozně důležitá označení:

- `can_be_ordered` určuje, zda lze zásobu z lokace uvažovat při alokaci objednávky.
- `is_terminal` určuje koncovou lokaci, na kterou se běžným přesunem nesmí vstupovat ani z ní odcházet.

Lokace pro procesy jsou v aktuálním seedu v sektoru `MAIN;SPEC`:

| Kód lokace | Účel | Terminál |
|---|---|---|
| `PRIJEM` | Místo prvotního zaevidování přijatého zboží. | Ne |
| `VYSKL` | Cílová pozice materiálu vychystaného pro objednávku. | Ne |
| `SHIP` | Koncová pozice při potvrzení nakládky zásilky. | Ano |

Backend tyto procesní cíle vyhledává podle cesty `MAIN;SPEC;<kód>` a kontroluje existenci/jednoznačnost lokace. Terminálová lokace se nevybírá jako libovolný text v transakci.

### 5.2 Produkty a zásoby

Produkt patří do typu produktu a ten do kategorie. Produkt nese kód, název, cenu, dobu trvanlivosti, příznak prodeje, bod doobjednání a minimální zásobu.

Fyzický stav se eviduje v `warehouse_item`. Jedna skladová položka představuje konkrétní ETI a obsahuje mimo jiné produkt, balení, množství, původ, datum příjmu, expiraci, lokaci a alokované množství. Množství se v současném materiálovém toku eviduje v kg jako celé číslo; pravidla obalu se při alokaci a rozdělení promítají do povolených množství.

Paleta je samostatný objekt s vlastním identifikátorem, lokací a příznakem uzavření. Vazební tabulka `pallet_warehouse_item` propojuje ETI a paletu; ETI je současně unikátní na této vazbě. V průběhu běžné manipulace systém eviduje pohyby skladových položek a jejich odkaz na paletu, nikoli samostatný skladový pohyb palety jako zásobní entity.

Pohled zásob rozlišuje fyzické množství, alokované množství a množství použitelné pro prodej. Zásoba přiřazená paletě se ve skladovém souhrnu dostupném pro prodej nezobrazuje jako volné množství. Konkrétní pravidla objednatelnosti, expirace a obalů dále vyhodnocuje backend při alokaci.

### 5.3 Nákupní objednávky a příjem

Nákupní objednávka je spojena s dodavatelem, zaměstnancem, stavem a položkami. Položka určuje produkt, objednané množství, zemi původu a již přijaté množství. Stavový model používá společnou referenční tabulku `status` a samostatnou historii změn.

Při příjmu pracovník přiřadí přijaté množství k položce objednávky a doplní údaje pro vznik skladových položek: balení, množství v balení, případně podbalení, zemi původu a expiraci. Backend vytváří WarehouseItem s unikátním ETI na lokaci `MAIN;SPEC;PRIJEM`, aktualizuje přijaté množství nákupní objednávky a zaznamená pohyb typu `RECEIVE`. Příjem může být rozdělen do více WarehouseItem podle skutečně přijatých skupin zboží.

Příjem je dostupný v rámci stavů, které backend povoluje (zejména `ENTERED` a `RELEASED`); validační pravidla kontrolují, že množství příjmu odpovídá nevyřízenému množství objednané položky. Události a kroky zaznamenávají průběh a výsledky zpracování.

### 5.4 Zákaznické objednávky a alokace

Zákaznická objednávka je navázána na zákazníka a obsahuje jednu nebo více položek. Položka objednávky odkazuje na konkrétní WarehouseItem (ETI), požadované množství a vyskladněné množství. Produkt se může v objednávce objevit ve více řádcích, pokud se potřebné množství alokuje z více ETI.

Při vytvoření objednávky nebo změně její položky backend:

1. Ověří stav produktu a dostupnost zásob.
2. Vyhledá položky produktu v lokacích označených jako objednatelné, s neprošlou expirací a kladným volným množstvím.
3. Seřadí kandidáty podle FEFO: nejbližší expirace, datum příjmu a identifikátor položky.
4. Alokuje množství v celých obchodních baleních a aktualizuje `allocated_quantity`.
5. Při nedostatku zásob operaci odmítne namísto vytvoření nekonzistentní částečné objednávky.

Při snížení objednávky nesmí výsledné množství klesnout pod již vyskladněné množství. Při rušení objednávky nebo odebírání položky se příslušná alokace uvolňuje podle stavových omezení.

### 5.5 Vyskladnění objednávky

Vyskladňovací obrazovka nabízí objednávky ve stavu `RELEASED`, které nejsou aktivně přidělené jinému pracovníkovi. Po otevření objednávky frontend zobrazuje úkoly pro konkrétní lokace/ETI, produkt, množství na ETI a množství, které zbývá vyskladnit.

Klíčová pravidla procesu:

- Objednávku si pracovník nárokuje časově omezeným claimem. Claim lze obnovovat heartbeat voláním a při opuštění uvolnit; jinému pracovníkovi se aktivně obsazená objednávka nenabízí.
- Při prvním vyskladnění backend automaticky vytvoří paletu; pracovník může přidat další. Otevřená paleta se váže na zásilku jedné objednávky, takže se na ni nemíchá materiál z jiné objednávky.
- Pokud z ETI vyskladňujeme jen část množství, backend vytvoří oddělenou skladovou položku pro přesouvané množství podle pravidel balení. Při odebrání množství z původního ETI sníží jeho alokaci.
- Vyskladněný materiál se přesune na `MAIN;SPEC;VYSKL` a vazba ETI-paleta se zaznamená. Systém zapisuje pohyb typu `PICK` a událost vyskladnění.
- Každý řádek objednávky se dokončuje samostatně. Po vyskladnění celého řádku se označí jako dokončený.
- Pokud pracovník objednávku opustí před dokončením, otevřené palety a zbývající úkoly lze znovu načíst a pokračovat po získání claimu.
- Při dokončení objednávky se zbývající neuzavřené palety uzavřou. Uzavřené palety se zapíší jako položky zásilky (`shipment_item`). Objednávka přejde do `FINISHED` až po dokončení všech jejích řádků.

Claim omezuje souběh práce, nenahrazuje databázové zámky. Backend při zápisu znovu ověřuje stav objednávky, vlastnictví claimu, příslušnost řádku a palety i dostupné množství.

### 5.6 Zásilky, balení a nakládka

Každá zákaznická objednávka má nejvýše jednu zásilku. Při uvolnění objednávky do stavu `RELEASED` vzniká zásilka ve stavu `ENTERED`. Po dokončení vyskladnění a přechodu objednávky do `FINISHED` se zásilka a její položky uvolní do stavu `RELEASED`.

**Balení:** pracovník si nárokuje zásilku ve stavu `RELEASED` a postupně potvrzuje zabalení jednotlivých uzavřených palet. Jedna položka zásilky odpovídá paletě. Po potvrzení všech palet přechází položky do `FINISHED` a zásilka do `FINISHED`.

**Nakládka:** pracovník si nárokuje zásilku ve stavu `FINISHED` a potvrzuje naložení jednotlivých palet. Backend ověří jejich vazbu k zásilce, stav, uzavření a shodu lokací obsažených ETI s lokací palety. Poté přesune každou skladovou položku i paletu na terminální `MAIN;SPEC;SHIP`, zapíše pohybové záznamy a označí položku zásilky jako `COMPLETED`. Po dokončení všech palet přechází zásilka do `COMPLETED`.

Standardní přesun nemůže přesouvat skladovou položku nebo paletu z terminálové lokace ani na ni. Terminál představuje konec evidovaného toku, ne smazání záznamu. Záznamy zůstávají zachované kvůli historii a integritě databáze.

### 5.7 Standardní skladové transakce

- **Přesun skladové položky:** mění lokaci konkrétní ETI a zapisuje `RELOCATE`; backend kontroluje alokaci, paletu, terminální lokace a existenci cíle.
- **Rozdělení položky:** vytvoří nový ETI pro oddělené množství a odpovídající movement/event; nelze rozdělit přidělenou paletovou položku a nelze překročit dostupné množství ani porušit balení.
- **Přesun palety:** přesouvá lokaci palety i jejích obsažených WarehouseItem jako jeden provozní celek; samostatný pohyb palety se nevede jako náhrada pohybů jejích položek.

### 5.8 Správa a referenční data

Backoffice poskytuje správu produktů a jejich kategorií/typů, zákazníků a kontaktů, dodavatelů, zaměstnanců a přihlašovacích účtů, oddělení a pracovních pozic, skladů/sektorů/lokací, směn, zemí, typů balení, stavů, typů sektorů, sekvencí ETI, modulů, oprávnění, rolí a vazeb mezi uživateli, rolemi a oprávněními. Povolené operace se liší podle modulu a oprávnění.

### 5.9 PDF a QR štítky

Backend generuje PDF šablony pro nákupní objednávku, zákaznickou objednávku, zásilku a jednoduchý QR štítek. Order a Shipment dokumenty obsahují podrobné údaje k předání nebo interní evidenci. QR obsahuje prostý text identifikátoru, nikoli URL. QR štítek zobrazuje kód a jeho textový obsah; může být vytvořen pro lokaci, WarehouseItem/ETI a paletu. Výstup lze vytisknout na běžném papíru ve formátu simulujícím štítkovou tiskárnu.

## 6. Datový model

Aktuální čisté schéma v `database/01_schema.sql` obsahuje 41 tabulek. Základní tabulky jsou vytvořeny v pořadí odpovídajícím jejich závislostem; cizí klíče, kontroly a indexy se doplňují po vytvoření potřebných tabulek.

| Oblast | Klíčové tabulky | Význam |
|---|---|---|
| Číselníky | `category`, `country`, `packaging`, `status`, `shift`, `sector_type` | Sdílené hodnoty používané v jednotlivých doménách. |
| Organizace a RBAC | `department`, `job_position`, `employee`, `employee_login`, `module`, `permission`, `role`, `employee_role`, `role_permission` | Zaměstnanci, účty a přístupová práva. |
| Sklad | `warehouse`, `sector`, `location`, `product`, `product_type`, `warehouse_item`, `pallet`, `pallet_warehouse_item` | Katalog, fyzická skladová zásoba a její umístění/palety. |
| Prodej | `customer`, `customer_contact`, `orders`, `order_items`, `order_status_history` | Zákazníci, objednávky, jejich alokace a historie stavů. |
| Nákup | `supplier`, `purchase_order`, `purchase_order_item`, `purchase_order_status_history` | Dodavatelské objednávky a příjem. |
| Expedice | `shipment`, `shipment_item` | Zásilka navázaná na objednávku a její palety. |
| Audit a pohyb | `event_log_definition`, `event_log`, `event_log_step`, `event_log_entity`, `stock_movement_definition`, `stock_movement` | Události, kroky, vazby na entity a materiálové pohyby. |
| Číslování | `eti_sequence` | Číselné sekvence pro identifikátory ETI. |

### 6.1 Hlavní vazby

```text
Category -> ProductType -> Product -> WarehouseItem -> Location
                                           |              |
                                           v              v
                                   PalletWarehouseItem  Sector -> Warehouse
                                           |
                                           v
                                         Pallet -> ShipmentItem -> Shipment -> Order
                                                                   ^          |
                                                                   |          v
                                                           Order (unique)  Customer
```

`OrderItem` odkazuje na konkrétní WarehouseItem a `Shipment` na objednávku. Databáze vynucuje mimo jiné unikátnost čísel ETI, vazbu jedné zásilky na objednávku a jednoznačnost lokací v rámci sektoru. Pohybové a auditní tabulky odkazují na zaměstnance, definici typu pohybu/události a související doménové záznamy.

### 6.2 Výchozí seed

`database/02_seed.sql` obsahuje referenční stavy, hlavní sklad, speciální sektor a lokace `PRIJEM`, `VYSKL` a `SHIP`, systémové moduly a role, typy pohybů a událostí, oprávnění a počáteční systémový účet/roli GOD. Seed není vývojová sada realistického skladu; pracovní testovací data lze udržovat odděleně podle potřeby.

Seed a schema jsou jednorázové inicializační skripty určené pro čistou databázi. Nejsou idempotentní migrační mechanismus pro běžící instalaci.

## 7. Stavové modely

Stavové kódy jsou uloženy v tabulce `status` a sdíleny napříč moduly. Konkrétní povolené přechody ověřují služby podle typu dokumentu.

| Objekt | Hlavní životní cyklus ve FRUGO 1.0 |
|---|---|
| Nákupní objednávka | `ENTERED` a `RELEASED` umožňují příjem podle obchodních pravidel; dosažení přijatého množství aktualizuje stav položky/objednávky dle implementovaných podmínek. |
| Objednávka | Po založení je možné ji spravovat podle stavových pravidel; `RELEASED` zpřístupní vyskladnění; `FINISHED` nastává po dokončení všech řádků; `BLOCKED` a `CANCELLED` se používají pro výjimky a ukončení. |
| Zásilka | Vzniká jako `ENTERED`; po dokončení objednávky se uvolní jako `RELEASED`; po zabalení všech palet je `FINISHED`; po naložení všech palet na terminál je `COMPLETED`. |
| Paleta / položka zásilky | Paleta se při vyskladnění otevře a při dokončení objednávky uzavře. Stav položky zásilky postupuje při balení a nakládce spolu s hlavním stavem zásilky. |

`FINISHED` a `COMPLETED` mají v hlavním toku odlišný význam: `FINISHED` u zásilky znamená, že jsou palety zabalené a připravené k nakládce; `COMPLETED` potvrzuje, že byly všechny palety naloženy do terminální lokace. `CANCELLED` je koncový stav pro zrušený záznam.

## 8. Bezpečnost a řízení přístupu

### 8.1 Autentizace

Přihlašovací údaje náleží zaměstnaneckému účtu `employee_login`, oddělenému od personální entity `employee`. Backend ověřuje heslo BCrypt encoderem a při úspěchu vydává JWT. JWT se používá jako Bearer token pro další chráněné požadavky. API je bezstavové a nepoužívá serverovou HTTP session.

Frontend po přihlášení ukládá JWT, uživatelské jméno, roli a permissions do `localStorage`. Změna hesla je dostupná přihlášenému uživateli v nabídce horní lišty.

### 8.2 Autorizace RBAC

Role nejsou pracovní pozice. `JobPosition` určuje organizační zařazení zaměstnance; `Role` obsahuje oprávnění k funkcím aplikace. Oprávnění jsou rozdělena do modulů a přes `role_permission` se přiřazují rolím; účty uživatelů získávají role přes `employee_role`.

Backend chrání endpointy anotacemi `@PreAuthorize` a kontrolou authority, například `ORDERS_PICK`, `SHIPMENTS_PROCESS`, `STOCKS_MOVE` nebo `PURCHASE_ORDERS_MANAGE`. Frontend podle oprávnění filtruje sidebar a chrání trasy přes `ProtectedRoute`. FE kontrola zlepšuje navigaci, ale backend zůstává bezpečnostní autoritou.

Role `GOD` je systémová záložní role se všemi počátečními permissions. Kód chrání její přiřazení oprávnění před běžnou editací. Zaměstnanecký seed účet GOD je technický systémový účet a nepředstavuje reálnou osobu.

Při vytvoření nového oprávnění backend současně přiřadí toto oprávnění roli `GOD`. Tím se zachovává úplný přístup systémové záložní role i při pozdějším rozšíření aplikace.

### 8.3 Zabezpečení souběhu práce

Vyskladnění objednávky a balení/nakládka zásilky používají časově omezený claim přiřazený zaměstnanci. Heartbeat prodlužuje nárok, uvolnění jej odstraní. Zápisové služby používají databázové zámky a znovu ověřují aktuální stav a vlastníka claimu, takže skrytí záznamu ve FE samo o sobě není ochranou proti souběžné změně.

## 9. Audit a provozní dohledatelnost

### 9.1 Event Log

Event Log zaznamenává typ události, zahájení a dokončení, zaměstnance, referenční identifikátor, doplňující data a související entity. Důležité vícekrokové operace zaznamenávají samostatné Event Log kroky s pořadím, popisem, stavem, případným chybovým kódem a zprávou. Stav události rozlišuje úspěch, částečný úspěch, selhání a průběh.

Události pokrývají mimo jiné CRUD změny, změny stavů, práci s rolemi a oprávněními, příjem, přesuny a rozdělení zásob, vyskladnění, uzavření palet, zabalení a naložení. Přesný seznam definic je seedován v `02_seed.sql` a služby volají `EventLogTrackingService`.

### 9.2 Skladové pohyby a historie stavů

`stock_movement` eviduje změny množství/lokace WarehouseItem a souvislosti jako zaměstnanec, paleta, objednávka, zásilka nebo nákupní objednávka. Typy pohybu jsou definované samostatným číselníkem. Historie objednávek a nákupních objednávek uchovává starý a nový stav, zaměstnance, čas a případnou poznámku.

Tyto tři pohledy se doplňují:

- Event Log popisuje obchodní operaci a její výsledek.
- Stock Movement popisuje materiálový dopad na konkrétní zásobu.
- Status History popisuje stavový přechod dokumentu.

## 10. Backoffice frontend

### 10.1 Navigace

Sidebar odděluje přehledy od transakcí a filtruje položky podle oprávnění. Hlavní skupiny zahrnují:

- **Sklad:** produkty, skladové položky, palety, přesuny položek/palet a rozdělení.
- **Objednávky a zásilky:** přehledy, vyskladnění objednávky, zabalení zásilky a nakládka.
- **Nákupní objednávky:** přehled, dodavatelé a příjem.
- **Sklady:** sklady, sektory, typy sektorů a lokace.
- **Administrace:** oddělení, zaměstnanci a zákazníci.
- **Oprávnění:** moduly, role a uživatelé.
- **Události a pohyby:** Event Log, skladové pohyby a historie stavů.
- **Referenční tabulky:** směny, stavy, země, balení a číselné řady ETI.

### 10.2 Hlavní obrazovky

FE obsahuje stránky pro přihlášení a dashboard, produkty, zásoby, palety, jejich přesun a rozdělení, zákaznické a nákupní objednávky, příjem, vyskladnění, zásilky, balení a nakládku, sklady a lokace, zaměstnance, oddělení, zákazníky, dodavatele, role, uživatele, moduly, číselníky a události.

### 10.3 UX a datové stavy

Seznamy používají opakovaně použitelné tabulky, sloupce, filtry a detailové modály. Formulářová logika je oddělena do hooks. Transakční stránky vyskladnění, balení a nakládky jsou složené z menších komponent a logiku mají v hooks; nepracují přes modalové wizardy, které by šlo nedopatřením zavřít. Lazy route loading odděluje většinu obrazovek do vlastních JS chunků.

Frontend zobrazuje loading, chybové a prázdné stavy podle konkrétního modulu. Stav přihlášení a přístupová oprávnění načítá z `localStorage`. API adresa se nastavuje přes `VITE_API_URL`.

## 11. REST API přehled

Backend poskytuje endpointy zejména pod těmito kořeny. Konkrétní seznam metod je veden v controllerech; tabulka shrnuje veřejné funkční oblasti, nikoli každý detail DTO.

| Prefix | Oblast | Typické operace |
|---|---|---|
| `/api/auth` | Přihlášení | Vydání JWT po ověření účtu. |
| `/api/account` | Účet | Změna hesla přihlášeného uživatele. |
| `/api/admin/products`, `/api/admin/warehouse-items` | Katalog a zásoby | Čtení, správa produktů a skladových položek, skladové transakce. |
| `/api/admin/warehouses` | Sklady | Správa skladů, sektorů a lokací. |
| `/api/admin/purchaseOrders` | Nákup | Správa nákupních objednávek, jejich stavů, položek, příjmu a PDF. |
| `/api/admin/orders` | Zákaznické objednávky | Přehledy, detail, správa položek/stavů a PDF. |
| `/api/admin/order-picking` | Vyskladnění | Seznam a detail práce, claim/heartbeat, potvrzení položky, palety a dokončení. |
| `/api/admin/shipments` | Zásilky | Přehledy, detail a PDF. |
| `/api/admin/shipments/packing`, `/api/admin/shipments/loading` | Balení a nakládka | Dostupné zásilky, claimy a potvrzení palet. |
| `/api/admin/eventLogs`, `/api/admin/stockMovements` | Audit | Prohlížení událostí, detailů a skladových pohybů. |
| `/api/admin/pdf-labels` | QR štítky | PDF štítků lokace, ETI a palety. |
| `/api/admin/...` | Administrace a číselníky | Zákazníci, zaměstnanci, dodavatelé, role, oprávnění, směny, země a další referenční údaje. |
| `/api/shop` | Vybrané zákaznické funkce | Výpis prodejných produktů/kategorií a PDF objednávky. |

Přístup k většině administračních endpointů vyžaduje Bearer JWT a konkrétní oprávnění. Přístup k vybraným endpointům shop a k autentizaci se řídí jejich konfigurací a neznamená, že aplikace obsahuje plnohodnotný veřejný e-shop.

## 12. Databáze a lokální prostředí

### 12.1 Profily

Docker Compose spouští PostgreSQL 17 v kontejneru `frugo-postgres` na lokálním portu 5432. Backend má lokální Spring profily:

| Profil | Databáze | Použití |
|---|---|---|
| `dev` | `frugo` | Běžný lokální vývoj a testovací data. |
| `prod` | `frugo_prod` | Oddělená produkčně podobná lokální databáze pro zkoušku čistého nasazení. |
| `test` | Konfigurace `application-test.properties` | Spring testovací kontext. |

Lokální `prod` je pouze profil/databáze na vývojářově počítači, ne vzdálená ostrá infrastruktura. Přepnutí profilu v IntelliJ Run Configuration vybírá jinou URL databáze.

### 12.2 Čistá instalace

1. Spusťte Docker Desktop.
2. V kořeni backend repozitáře spusťte `docker compose up -d postgres`.
3. Vytvořte požadovanou databázi (`frugo` nebo `frugo_prod`).
4. Pro čistou databázi aplikujte `database/01_schema.sql` a potom `database/02_seed.sql` přes PostgreSQL klienta.
5. V IntelliJ spusťte konfiguraci profilu `dev` nebo `prod`.
6. V FE nastavte `VITE_API_URL=http://localhost:8080`, nainstalujte npm balíčky a spusťte Vite.

Schema vytváří strukturu a vazby; seed vytváří výchozí data. Znovuspuštění těchto skriptů nad již inicializovanou databází není bezpečný způsob aktualizace. Změny existující databáze je třeba řešit novým migračním/upgrade postupem, který pro FRUGO 1.0 není nahrazen automatickým Flyway během lokálního startu.

### 12.3 Konfigurace backendu a frontendu

- Spring `dev` používá databázi `frugo` a Flyway je vypnutý.
- Spring `prod` používá databázi `frugo_prod` a Flyway je vypnutý.
- Hibernate používá `ddl-auto=validate`, tedy ověřuje kompatibilitu entit se schématem místo automatického vytváření tabulek.
- Frontend získává API base URL z `VITE_API_URL`; doporučená lokální hodnota je `http://localhost:8080`.
- Hesla a tajné hodnoty v uvedených lokálních konfiguracích jsou vývojové hodnoty. Ostré prostředí musí používat vlastní správu tajemství.

## 13. Spuštění a kontrola

### 13.1 Backend

Po spuštění PostgreSQL a výběru profilu lze backend spustit z IntelliJ IDEA přes Spring Boot konfiguraci, případně příkazem `mvnw.cmd spring-boot:run` z backend repozitáře. Standardní API adresa je `http://localhost:8080`.

### 13.2 Frontend

V repozitáři FE:

```powershell
npm ci
# v .env.local nastavte VITE_API_URL=http://localhost:8080
npm run dev
```

Vite obvykle zpřístupní aplikaci na `http://localhost:5173`. Backend a databáze musí běžet zvlášť pro ruční používání aplikace.

### 13.3 Testy a profilování

- `npm test` spouští FE unit testy Vitest a React Testing Library. Aktuální sada má 10 testů ve 3 souborech a ověřuje mimo jiné oprávnění, chráněné routy a hook změny hesla.
- `npm run test:e2e` spouští 4 Playwright scénáře v Chromium: úspěšné/neúspěšné přihlášení, ochranu dashboardu a změnu hesla. Před prvním během je nutné `npx playwright install chromium`. Testy stubují autentizační API a pro tento běh nepotřebují backend ani databázi.
- `npm run build` provádí TypeScript build a vytvoří produkční FE bundle.
- `npm run lint` spouští ESLint. Při aktuálním ověřování kompletní lint stále hlásil 38 chyb ve starších hooks; cílené kontroly souborů přidaných pro testy/profilování prošly.
- Lighthouse měření bylo provedeno nad lokálním produkčním buildem na vstupní přihlašovací stránce. Naměřilo skóre Performance 100 a po route code-splittingu počáteční přenesená data klesla z 297 KiB na 148 KiB. Toto měření není automatický benchmark a nevypovídá o každé transakční stránce ani skutečné síti.
- Backend má Spring Boot kontextový test a testy Event Log tracking služby. Před vydáním je vhodné spustit celý backendový test suite příkazem `mvnw.cmd test`.

## 14. Současné limity a další rozvoj

FRUGO 1.0 dokončuje základní hlavní tok zboží, ale záměrně neřeší všechny možné skladové situace. Další fáze se mohou zaměřit zejména na:

- speciální objednávky s výběrem konkrétních ETI nebo prodejem za jiným účelem/cenou;
- další důvody výdeje a vratky materiálu;
- rozšířené provozní výjimky a řízení ručních zásahů;
- E2E testy propojující FE s testovacím backendem a databází pro příjem, vyskladnění, balení a nakládku;
- výkonové měření reprezentativních dashboardových a transakčních tras;
- vyřešení stávajících kompletních ESLint chyb v hookách;
- migrační postup pro aktualizaci už existující databáze a oddělení tajných údajů od lokální konfigurace;
- ověření seeding/počátečního nastavení pro zcela nového uživatele podle odevzdávacího prostředí.

Uvedené body jsou navazující rozvoj, ne tvrzení, že současný hlavní tok není funkční. Nasazení pro školní předání je vhodné provést z čistých SQL skriptů a zkontrolovat konfiguraci databáze, přihlašovacího účtu a potřebných procesních lokací.

## 15. Slovník pojmů

| Pojem | Význam ve FRUGO |
|---|---|
| ETI | Jedinečný identifikátor konkrétní skladové položky/WarehouseItem. |
| WarehouseItem | Evidence konkrétního produktu a jeho množství, balení, expirace a lokace. |
| Alokace | Rezervace části WarehouseItem pro konkrétní objednávku; snižuje volné množství. |
| Paleta | Fyzický nosič jedné nebo více WarehouseItem v rámci jedné objednávky/zásilky. |
| Claim | Časově omezený nárok pracovníka na zpracování objednávky nebo zásilky. |
| FEFO | Výběr zásob nejdříve podle nejbližší expirace (First Expired, First Out). |
| Terminálová lokace | Koncová lokace, která je v běžném přesunu zakázána jako zdroj i cíl. |
| Event Log | Auditní stopa obchodních operací a jejich kroků. |
| Stock Movement | Záznam materiálového pohybu skladové položky. |
| RBAC | Řízení přístupu přiřazováním oprávnění rolím a rolí uživatelům. |

## 16. Podklady a hranice dokumentace

Dokument navazuje na projektové dokumentace Fází 2, 3 a 4, ale popis současného chování ověřuje vůči aktuálním zdrojovým souborům backendu a frontendu, SQL schématu a seedu. Starší texty slouží jako vývojová historie; plánované funkce z těchto dokumentů nejsou automaticky považovány za dokončené. Dokument popisuje lokální vývojovou architekturu FRUGO 1.0 a nenahrazuje instalační ani provozní bezpečnostní dokumentaci pro veřejné nasazení.
