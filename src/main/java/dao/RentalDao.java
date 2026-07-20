package dao;

import entity.Rental;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

import java.util.Optional;

public class RentalDao extends GenericDao<Rental> {
    public RentalDao(SessionFactory sessionFactory) {
        super(Rental.class, sessionFactory);
    }

    public Optional<Rental> findAnyUnreturned(Session session) {
        return session.createQuery(
                        "select r from Rental r where r.returnDate is null order by r.id", Rental.class)
                .setMaxResults(1)
                .uniqueResultOptional();
    }

    public Optional<Rental> findAnyUnreturned() {
        return executeRead(this::findAnyUnreturned);
    }
    public Rental getAnyUnreturnedRental(Session session) {
        return findAnyUnreturned(session).orElse(null);
    }

    public Rental getAnyUnreturnedRental() {
        return findAnyUnreturned().orElse(null);
    }
}
