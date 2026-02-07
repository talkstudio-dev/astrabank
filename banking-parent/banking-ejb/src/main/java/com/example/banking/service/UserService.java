package com.example.banking.service;

import com.example.banking.exception.BankingNotFoundException;
import com.example.banking.model.User;
import org.mindrot.jbcrypt.BCrypt;

import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import java.util.List;

@Stateless
public class UserService {

    @PersistenceContext(unitName = "bankingPU")
    private EntityManager entityManager;

    public User create(User user, String rawPassword) {
        if (rawPassword == null || rawPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("Password is required");
        }
        user.setPasswordHash(hashPassword(rawPassword));
        entityManager.persist(user);
        return user;
    }

    public User find(Long id) {
        User user = entityManager.find(User.class, id);
        if (user == null) {
            throw new BankingNotFoundException("User not found: " + id);
        }
        return user;
    }

    public List<User> list() {
        return entityManager.createQuery("select u from User u order by u.id", User.class)
                .getResultList();
    }

    public User update(Long id, User updated, String rawPassword) {
        User existing = find(id);
        existing.setName(updated.getName());
        existing.setEmail(updated.getEmail());
        if (rawPassword != null && !rawPassword.trim().isEmpty()) {
            existing.setPasswordHash(hashPassword(rawPassword));
        }
        return existing;
    }

    public User findByEmail(String email) {
        TypedQuery<User> query = entityManager.createQuery(
                "select u from User u where u.email = :email", User.class);
        List<User> results = query.setParameter("email", email).getResultList();
        return results.isEmpty() ? null : results.get(0);
    }

    public boolean verifyPassword(User user, String rawPassword) {
        if (user == null || rawPassword == null || user.getPasswordHash() == null) {
            return false;
        }
        return BCrypt.checkpw(rawPassword, user.getPasswordHash());
    }

    public void delete(Long id) {
        User existing = find(id);
        entityManager.remove(existing);
    }

    private String hashPassword(String rawPassword) {
        return BCrypt.hashpw(rawPassword, BCrypt.gensalt(12));
    }
}
