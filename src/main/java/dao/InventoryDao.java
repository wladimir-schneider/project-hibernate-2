package dao;

import entity.Inventory;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

import java.util.Optional;

public class InventoryDao extends GenericDao<Inventory> {
    public InventoryDao(SessionFactory sessionFactory) {
        super(Inventory.class, sessionFactory);
    }

    public Optional<Inventory> findAvailable(Session session) {
        String hql = """
                select i
                from Inventory i
                where not exists (
                    select r.id
                    from Rental r
                    where r.inventory = i and r.returnDate is null
                )
                order by i.id
                """;
        return session.createQuery(hql, Inventory.class)
                .setMaxResults(1)
                .uniqueResultOptional();
    }

    public Optional<Inventory> findAvailable() {
        return executeRead(this::findAvailable);
    }
}
