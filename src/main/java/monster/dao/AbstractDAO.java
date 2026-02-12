package monster.dao;

import grep.database.DBJPA;

import javax.persistence.EntityManager;

public abstract class AbstractDAO {
    protected EntityManager getEntityManager() {
        return DBJPA.getEntityManager();
    }

    protected void closeSession(EntityManager session) {
        DBJPA.closeSession(session);
    }
}
