import dao.*;
import entity.*;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import org.hibernate.cfg.Environment;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class Main implements AutoCloseable {
    private final SessionFactory sessionFactory;

    private final ActorDao actorDao;
    private final AddressDao addressDao;
    private final CategoryDao categoryDao;
    private final CityDao cityDao;
    private final CountryDao countryDao;
    private final CustomerDao customerDao;
    private final FilmDao filmDao;
    private final FilmTextDao filmTextDao;
    private final InventoryDao inventoryDao;
    private final LanguageDao languageDao;
    private final PaymentDao paymentDao;
    private final RentalDao rentalDao;
    private final StaffDao staffDao;
    private final StoreDao storeDao;

    public Main() {
        this(buildSessionFactory());
    }

    public Main(SessionFactory sessionFactory) {
        this.sessionFactory = Objects.requireNonNull(sessionFactory);
        actorDao = new ActorDao(sessionFactory);
        addressDao = new AddressDao(sessionFactory);
        categoryDao = new CategoryDao(sessionFactory);
        cityDao = new CityDao(sessionFactory);
        countryDao = new CountryDao(sessionFactory);
        customerDao = new CustomerDao(sessionFactory);
        filmDao = new FilmDao(sessionFactory);
        filmTextDao = new FilmTextDao(sessionFactory);
        inventoryDao = new InventoryDao(sessionFactory);
        languageDao = new LanguageDao(sessionFactory);
        paymentDao = new PaymentDao(sessionFactory);
        rentalDao = new RentalDao(sessionFactory);
        staffDao = new StaffDao(sessionFactory);
        storeDao = new StoreDao(sessionFactory);
    }

    private static SessionFactory buildSessionFactory() {
        Configuration configuration = new Configuration().configure();
        configuration.addAnnotatedClass(Actor.class);
        configuration.addAnnotatedClass(Address.class);
        configuration.addAnnotatedClass(Category.class);
        configuration.addAnnotatedClass(City.class);
        configuration.addAnnotatedClass(Country.class);
        configuration.addAnnotatedClass(Customer.class);
        configuration.addAnnotatedClass(Film.class);
        configuration.addAnnotatedClass(FilmText.class);
        configuration.addAnnotatedClass(Inventory.class);
        configuration.addAnnotatedClass(Language.class);
        configuration.addAnnotatedClass(Payment.class);
        configuration.addAnnotatedClass(Rental.class);
        configuration.addAnnotatedClass(Staff.class);
        configuration.addAnnotatedClass(Store.class);

        overrideFromEnvironment(configuration, Environment.URL, "DB_URL");
        overrideFromEnvironment(configuration, Environment.USER, "DB_USER");
        overrideFromEnvironment(configuration, Environment.PASS, "DB_PASSWORD");
        overrideFromEnvironment(configuration, Environment.SHOW_SQL, "HIBERNATE_SHOW_SQL");
        overrideFromEnvironment(configuration, Environment.HBM2DDL_AUTO, "HIBERNATE_DDL_AUTO");

        String jdbcUrl = configuration.getProperties().getProperty(Environment.URL);
        configuration.setProperty(Environment.URL, setJdbcParameter(jdbcUrl, "yearIsDateType", "false"));
        configuration.setProperty(Environment.URL, setJdbcParameter(
                configuration.getProperties().getProperty(Environment.URL), "tinyInt1isBit", "true"));
        return configuration.buildSessionFactory();
    }

    private static String setJdbcParameter(String url, String name, String value) {
        if (url == null || url.isBlank()) {
            return url;
        }

        int queryStart = url.indexOf('?');
        String base = queryStart >= 0 ? url.substring(0, queryStart) : url;
        String query = queryStart >= 0 ? url.substring(queryStart + 1) : "";
        StringBuilder updated = new StringBuilder();
        boolean replaced = false;

        if (!query.isBlank()) {
            for (String parameter : query.split("&")) {
                if (parameter.isBlank()) {
                    continue;
                }
                int equals = parameter.indexOf('=');
                String parameterName = equals >= 0 ? parameter.substring(0, equals) : parameter;
                if (parameterName.equalsIgnoreCase(name)) {
                    parameter = name + "=" + value;
                    replaced = true;
                }
                if (!updated.isEmpty()) {
                    updated.append('&');
                }
                updated.append(parameter);
            }
        }

        if (!replaced) {
            if (!updated.isEmpty()) {
                updated.append('&');
            }
            updated.append(name).append('=').append(value);
        }
        return base + "?" + updated;
    }

    private static void overrideFromEnvironment(Configuration configuration, String property, String environmentName) {
        String value = System.getenv(environmentName);
        if (value != null && !value.isBlank()) {
            configuration.setProperty(property, value);
        }
    }

    /** Method name used in the assignment video. */
    public Customer createCustomer() {
        return createNewCustomer();
    }

    /** Point 6: creates address and customer in one transaction. */
    public Customer createNewCustomer() {
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Store store = storeDao.getItems(session, 0, 1).stream()
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("No store exists"));

                String preferredCity = System.getenv().getOrDefault("CUSTOMER_CITY", "Aurora");
                City city = cityDao.findByName(session, preferredCity)
                        .orElseGet(() -> cityDao.getItems(session, 0, 1).stream()
                                .findFirst()
                                .orElseThrow(() -> new IllegalStateException("No city exists")));

                Address address = new Address();
                address.setAddress("48 Hibernate Street");
                address.setDistrict("Java District");
                address.setCity(city);
                address.setPostalCode("10115");
                address.setPhone("+49-30-5550100");
                addressDao.save(session, address);

                Customer customer = new Customer();
                customer.setStore(store);
                customer.setFirstName("Vasya");
                customer.setLastName("Hibernate");
                customer.setEmail("vasya.hibernate@example.com");
                customer.setAddress(address);
                customer.setActive(true);
                customerDao.save(session, customer);

                transaction.commit();
                return customer;
            } catch (RuntimeException exception) {
                rollback(transaction);
                throw exception;
            }
        }
    }

    /** Point 7: returns one currently rented inventory item. */
    public Rental customerReturnInventoryToStore() {
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Rental rental = rentalDao.findAnyUnreturned(session)
                        .orElseThrow(() -> new IllegalStateException("No unreturned rental exists"));
                rental.setReturnDate(LocalDateTime.now());
                rentalDao.update(session, rental);
                transaction.commit();
                return rental;
            } catch (RuntimeException exception) {
                rollback(transaction);
                throw exception;
            }
        }
    }

    /** Point 8: rents an available inventory item and records the payment atomically. */
    public Rental customerRentInventory(Customer customer) {
        if (customer == null || customer.getId() == null) {
            throw new IllegalArgumentException("A persisted customer is required");
        }
        return customerRentInventory(customer.getId());
    }

    public Rental customerRentInventory(short customerId) {
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Customer customer = customerDao.getById(session, customerId);
                if (customer == null) {
                    throw new IllegalArgumentException("Customer not found: " + customerId);
                }

                Inventory inventory = inventoryDao.findAvailable(session)
                        .orElseGet(() -> createInventoryForFilmWithoutInventory(session));
                Store store = inventory.getStore();
                Staff staff = store.getManager();
                if (staff == null) {
                    throw new IllegalStateException("Store has no manager/staff member");
                }

                Rental rental = new Rental();
                rental.setRentalDate(LocalDateTime.now());
                rental.setInventory(inventory);
                rental.setCustomer(customer);
                rental.setStaff(staff);
                rentalDao.save(session, rental);

                Payment payment = new Payment();
                payment.setCustomer(customer);
                payment.setStaff(staff);
                payment.setRental(rental);
                payment.setAmount(inventory.getFilm().getRentalRate());
                payment.setPaymentDate(LocalDateTime.now());
                paymentDao.save(session, payment);

                transaction.commit();
                return rental;
            } catch (RuntimeException exception) {
                rollback(transaction);
                throw exception;
            }
        }
    }

    private Inventory createInventoryForFilmWithoutInventory(Session session) {
        Film film = filmDao.findWithoutInventory(session)
                .orElseThrow(() -> new IllegalStateException("No rentable inventory or film without inventory exists"));
        Store store = storeDao.getItems(session, 0, 1).stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No store exists"));
        Inventory inventory = new Inventory();
        inventory.setFilm(film);
        inventory.setStore(store);
        return inventoryDao.save(session, inventory);
    }

    /** Method name used in the assignment video. */
    public Film newFilmWasMade() {
        return createNewFilm();
    }

    /** Point 9: creates film, actor/category links and film_text in one transaction. */
    public Film createNewFilm() {
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                Language language = languageDao.getItems(session, 0, 20).stream()
                        .findAny()
                        .orElseThrow(() -> new IllegalStateException("No language exists"));
                List<Category> categories = categoryDao.getItems(session, 0, 5);
                List<Actor> actors = actorDao.getItems(session, 0, 20);
                if (categories.isEmpty() || actors.isEmpty()) {
                    throw new IllegalStateException("Actors and categories are required");
                }

                Film film = new Film();
                film.setTitle("HIBERNATE FINAL PROJECT");
                film.setDescription("A film created transactionally by Hibernate.");
                film.setReleaseYear(Year.now());
                film.setLanguage(language);
                film.setOriginalLanguage(language);
                film.setRentalDuration((byte) 3);
                film.setRentalRate(new BigDecimal("4.99"));
                film.setLength((short) 120);
                film.setReplacementCost(new BigDecimal("19.99"));
                film.setRating(Rating.NC17);
                film.setSpecialFeatures(EnumSet.of(Features.TRAILERS, Features.COMMENTARIES));
                film.setCategories(new HashSet<>(categories));
                film.setActors(new HashSet<>(actors));
                filmDao.save(session, film);

                FilmText filmText = new FilmText();
                filmText.setFilm(film);
                filmText.setTitle(film.getTitle());
                filmText.setDescription(film.getDescription());
                filmTextDao.save(session, filmText);

                transaction.commit();
                return film;
            } catch (RuntimeException exception) {
                rollback(transaction);
                throw exception;
            }
        }
    }

    private static void rollback(Transaction transaction) {
        if (transaction != null && transaction.isActive()) {
            transaction.rollback();
        }
    }

    @Override
    public void close() {
        sessionFactory.close();
    }


    private static String[] normalizeArguments(String[] args) {
        if (args.length == 0) {
            String execArgs = System.getProperty("exec.args");
            return splitArguments(execArgs);
        }
        if (args.length == 1 && args[0].startsWith("-Dexec.args=")) {
            return splitArguments(args[0].substring("-Dexec.args=".length()));
        }
        return args;
    }

    private static String[] splitArguments(String value) {
        if (value == null || value.isBlank()) {
            return new String[0];
        }
        return value.trim().split("\\s+");
    }

    public static void main(String[] args) {
        args = normalizeArguments(args);
        if (args.length == 0) {
            System.out.println("Commands: create-customer | return-rental | rent <customerId> | create-film");
            return;
        }

        try (Main application = new Main()) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "create-customer" -> {
                    Customer customer = application.createNewCustomer();
                    System.out.println("Created customer id=" + customer.getId());
                }
                case "return-rental" -> {
                    Rental rental = application.customerReturnInventoryToStore();
                    System.out.println("Returned rental id=" + rental.getId());
                }
                case "rent" -> {
                    if (args.length < 2) {
                        throw new IllegalArgumentException("Usage: rent <customerId>");
                    }
                    Rental rental = application.customerRentInventory(Short.parseShort(args[1]));
                    System.out.println("Created rental id=" + rental.getId());
                }
                case "create-film" -> {
                    Film film = application.createNewFilm();
                    System.out.println("Created film id=" + film.getId());
                }
                default -> throw new IllegalArgumentException("Unknown command: " + args[0]);
            }
        }
    }
}
