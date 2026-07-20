package dao;

import entity.Film;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

import java.util.Optional;

public class FilmDao extends GenericDao<Film> {
    public FilmDao(SessionFactory sessionFactory) {
        super(Film.class, sessionFactory);
    }

    public Optional<Film> findWithoutInventory(Session session) {
        String hql = """
                select f
                from Film f
                where not exists (
                    select i.id
                    from Inventory i
                    where i.film = f
                )
                order by f.id
                """;
        return session.createQuery(hql, Film.class)
                .setMaxResults(1)
                .uniqueResultOptional();
    }

    public Optional<Film> findWithoutInventory() {
        return executeRead(this::findWithoutInventory);
    }
    public Film getFirstAvailableFilmForRent(Session session) {
        return findWithoutInventory(session).orElse(null);
    }

    public Film getFirstAvailableFilmForRent() {
        return findWithoutInventory().orElse(null);
    }
}
