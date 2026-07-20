package dao;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public class GenericDao<T> {
    private final Class<T> entityClass;
    protected final SessionFactory sessionFactory;

    public GenericDao(Class<T> entityClass, SessionFactory sessionFactory) {
        this.entityClass = Objects.requireNonNull(entityClass);
        this.sessionFactory = Objects.requireNonNull(sessionFactory);
    }

    public T getById(Session session, Object id) {
        return session.get(entityClass, id);
    }

    public T get(Session session, Object id) {
        return getById(session, id);
    }

    public T getById(Object id) {
        return executeRead(session -> getById(session, id));
    }

    public T get(Object id) {
        return getById(id);
    }

    public List<T> getItems(Session session, int offset, int count) {
        if (offset < 0 || count < 1) {
            throw new IllegalArgumentException("offset must be >= 0 and count must be > 0");
        }
        return session.createQuery("from " + entityClass.getSimpleName() + " e order by e.id", entityClass)
                .setFirstResult(offset)
                .setMaxResults(count)
                .getResultList();
    }

    public List<T> getItems(int offset, int count) {
        return executeRead(session -> getItems(session, offset, count));
    }

    public List<T> getAll(Session session) {
        return session.createQuery("from " + entityClass.getSimpleName() + " e order by e.id", entityClass)
                .getResultList();
    }

    public List<T> getAll() {
        return executeRead(this::getAll);
    }

    public T save(Session session, T entity) {
        session.persist(entity);
        return entity;
    }

    public T save(T entity) {
        return executeWrite(session -> save(session, entity));
    }

    public T update(Session session, T entity) {
        return session.merge(entity);
    }

    public T update(T entity) {
        return executeWrite(session -> update(session, entity));
    }

    public void delete(Session session, T entity) {
        session.remove(session.contains(entity) ? entity : session.merge(entity));
    }

    public void delete(T entity) {
        executeWrite(session -> {
            delete(session, entity);
            return null;
        });
    }

    public boolean deleteById(Session session, Object id) {
        T entity = getById(session, id);
        if (entity == null) {
            return false;
        }
        session.remove(entity);
        return true;
    }

    public boolean deleteById(Object id) {
        return executeWrite(session -> deleteById(session, id));
    }

    protected <R> R executeRead(Function<Session, R> action) {
        try (Session session = sessionFactory.openSession()) {
            return action.apply(session);
        }
    }

    protected <R> R executeWrite(Function<Session, R> action) {
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                R result = action.apply(session);
                transaction.commit();
                return result;
            } catch (RuntimeException exception) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw exception;
            }
        }
    }
}
