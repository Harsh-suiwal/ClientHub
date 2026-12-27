package com.clienthub.user;

import com.clienthub.common.BaseRepository;
import com.clienthub.common.Page;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository extends BaseRepository<User> {

    public UserRepository() {
        super(User.class);
    }

    public Optional<User> findByEmail(String email) {
        return em.createQuery("select u from User u where u.email = :email", User.class)
                .setParameter("email", email).getResultStream().findFirst();
    }

    public List<User> findActive(Role role) {
        return em.createQuery("select u from User u where u.role = :role and u.active = true order by u.fullName",
                User.class).setParameter("role", role).getResultList();
    }

    public Page<User> search(String text, int page) {
        String where = " where u.fullName like :text or u.email like :text";
        String pattern = "%" + text + "%";
        long total = em.createQuery("select count(u) from User u" + where, Long.class)
                .setParameter("text", pattern).getSingleResult();
        return page(em.createQuery("select u from User u left join fetch u.client" + where
                + " order by u.role, u.fullName", User.class).setParameter("text", pattern), total, page);
    }

    /** SELECT ... FOR UPDATE on one user. A second request for the same user waits here. */
    public User lock(Long id) {
        return em.find(User.class, id, LockModeType.PESSIMISTIC_WRITE);
    }
}
