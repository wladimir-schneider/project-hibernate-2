# project-hibernate-2

Finalized Hibernate project for assignment points 6–9.

## Implemented

- Generic typed DAO with CRUD operations and pagination.
- DAO classes for all mapped entities.
- `CityDao.findByName(...)`.
- `RentalDao.findAnyUnreturned(...)`.
- `InventoryDao.findAvailable(...)`, which accepts inventory never rented or already returned.
- `FilmDao.findWithoutInventory(...)` as a fallback for creating a first inventory record.
- Transactional creation of a customer and its address (`createCustomer` / `createNewCustomer`).
- Transactional return of a rented inventory item.
- Transactional rental plus payment.
- Transactional creation of a film, actor/category links, and `film_text` (`newFilmWasMade` / `createNewFilm`).
- Converters for `rating`, `special_features`, and MySQL `YEAR`.
- Correct shared primary-key mapping for `film_text` using `@MapsId`.

## Database setup

Import `src/main/resources/dump-hibernate-2.sql` into a MySQL database named `movie`.
The default connection is configured for local MySQL:

- URL: `jdbc:mysql://localhost:3306/movie`
- user: `root`
- password: `root`

Override these without changing source code:

```bash
export DB_URL='jdbc:mysql://localhost:3306/movie?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&yearIsDateType=false&tinyInt1isBit=true'
export DB_USER='root'
export DB_PASSWORD='your-password'
```

Optional settings:

```bash
export CUSTOMER_CITY='Aurora'
export HIBERNATE_SHOW_SQL='true'
export HIBERNATE_DDL_AUTO='validate'
```

## Build and run

Requires Java 21 and Maven.

```bash
mvn clean package
mvn exec:java -Dexec.args="create-customer"
mvn exec:java -Dexec.args="return-rental"
mvn exec:java -Dexec.args="rent 1"
mvn exec:java -Dexec.args="create-film"
```

The commands modify the database. Create a backup before running them repeatedly.

### IntelliJ run configuration

When running `Main` directly in IntelliJ, put only the command into **Program arguments**:

```text
create-customer
```

The project also accepts the accidentally passed form `-Dexec.args=create-customer`, but that form is normally only needed on the Maven command line.

### MySQL JDBC type handling

Connector/J reports signed `TINYINT(1)` columns as JDBC `BIT` by default and treats MySQL `YEAR` as a date unless configured otherwise. The project therefore:

- maps `customer.active` and `staff.active` explicitly as JDBC `BIT`;
- forces `tinyInt1isBit=true` and `yearIsDateType=false` in the effective JDBC URL;
- maps the MySQL `CHAR`, `ENUM`, `SET`, `YEAR`, and `BLOB` columns to the JDBC types returned by Connector/J.

These URL parameters are added even when `DB_URL` is supplied through the environment.

## Database-design issues found

1. **`film_text.film_id` has no foreign-key constraint to `film.film_id`.** This permits orphan text rows. Add a foreign key with appropriate update/delete behavior.
2. **`original_language_id` is almost entirely `NULL` in the supplied data.** If the field is not used by the domain, remove it; otherwise define when it must be populated.
3. **`special_features` uses a MySQL `SET`.** This violates normalization and makes filtering or extending feature types harder. Prefer a `feature` table and a `film_feature` join table.
4. **`rating` stores values such as `PG-13` and `NC-17`.** These require explicit Java conversion. A lookup table or stable code column would be easier to evolve.
5. **Identifier names and Java types are inconsistent across tables.** IDs use `tinyint`, `smallint`, `mediumint`, and `int`; this prevents a clean common base entity and increases mapping errors.
6. **`last_update` is not defined consistently.** Some columns are nullable and others are not. Standardize audit columns and their database defaults.
7. **The schema has circular references between `store.manager_staff_id` and `staff.store_id`.** Inserts and migrations require special ordering. Consider separating manager assignment from the core store/staff foreign keys.
8. **A film's availability is derived indirectly from inventory and rental history.** For high concurrency, use locking and a clear invariant to prevent two customers renting the same inventory simultaneously.
9. **No customer rating/review structure is present.** If film ratings are expected after rentals, add a dedicated review table rather than overloading the film master rating.
