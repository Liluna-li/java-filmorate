package ru.yandex.practicum.filmorate.storage.user;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.BeanPropertySqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Repository
public class UserDbStorage implements UserStorage {
    private static final RowMapper<User> USER_MAPPER = (rs, row) -> {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setEmail(rs.getString("email"));
        user.setLogin(rs.getString("login"));
        user.setName(rs.getString("name"));
        user.setBirthday(rs.getObject("birthday", LocalDate.class));
        return user;
    };

    private final JdbcTemplate jdbc;
    private final SimpleJdbcInsert insert;

    public UserDbStorage(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        insert = new SimpleJdbcInsert(jdbc).withTableName("users")
                .usingColumns("email", "login", "name", "birthday").usingGeneratedKeyColumns("id");
    }

    @Override
    public User create(User user) {
        Number id = insert.executeAndReturnKey(new BeanPropertySqlParameterSource(user));
        user.setId(id.longValue());
        return user;
    }

    @Override
    public User update(User user) {
        int updated = jdbc.update("UPDATE users SET email = ?, login = ?, name = ?, birthday = ? WHERE id = ?",
                user.getEmail(), user.getLogin(), user.getName(), user.getBirthday(), user.getId());
        if (updated == 0) {
            throw missing(user.getId());
        }
        return user;
    }

    @Override
    public User getById(Long id) {
        return jdbc.query("SELECT * FROM users WHERE id = ?", USER_MAPPER, id)
                .stream().findFirst().orElseThrow(() -> missing(id));
    }

    @Override
    public List<User> findAll() {
        return jdbc.query("SELECT * FROM users ORDER BY id", USER_MAPPER);
    }

    @Override
    @Transactional
    public User delete(Long id) {
        User user = getById(id);
        jdbc.update("DELETE FROM users WHERE id = ?", id);
        return user;
    }

    @Override
    public void addFriend(Long userId, Long friendId) {
        jdbc.update("MERGE INTO friendships (user_id, friend_id) KEY (user_id, friend_id) VALUES (?, ?)",
                userId, friendId);
    }

    @Override
    public void removeFriend(Long userId, Long friendId) {
        jdbc.update("DELETE FROM friendships WHERE user_id = ? AND friend_id = ?", userId, friendId);
    }

    @Override
    public Set<Long> getFriendIds(Long userId) {
        getById(userId);
        return new LinkedHashSet<>(jdbc.queryForList(
                "SELECT friend_id FROM friendships WHERE user_id = ? ORDER BY friend_id", Long.class, userId));
    }

    @Override
    public List<User> getFriends(Long userId) {
        getById(userId);
        return jdbc.query("""
                SELECT u.* FROM users u
                JOIN friendships f ON f.friend_id = u.id
                WHERE f.user_id = ? ORDER BY u.id
                """, USER_MAPPER, userId);
    }

    @Override
    public List<User> getCommonFriends(Long userId, Long otherId) {
        getById(userId);
        getById(otherId);
        return jdbc.query("""
                SELECT u.* FROM users u
                JOIN friendships a ON a.friend_id = u.id
                JOIN friendships b ON b.friend_id = u.id
                WHERE a.user_id = ? AND b.user_id = ? ORDER BY u.id
                """, USER_MAPPER, userId, otherId);
    }

    private NotFoundException missing(Long id) {
        return new NotFoundException("Пользователь с id=" + id + " не найден.");
    }
}
