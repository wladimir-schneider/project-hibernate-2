package dao;

import entity.City;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

import java.util.Optional;

public class CityDao extends GenericDao<City> {
    public CityDao(SessionFactory sessionFactory) {
        super(City.class, sessionFactory);
    }

    public Optional<City> findByName(Session session, String name) {
        return session.createQuery("select c from City c where c.city = :name order by c.id", City.class)
                .setParameter("name", name)
                .setMaxResults(1)
                .uniqueResultOptional();
    }

    public Optional<City> findByName(String name) {
        return executeRead(session -> findByName(session, name));
    }
    public City getByName(Session session, String name) {
        return findByName(session, name).orElse(null);
    }

    public City getByName(String name) {
        return findByName(name).orElse(null);
    }
}
