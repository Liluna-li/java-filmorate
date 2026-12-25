package ru.yandex.practicum.filmorate.storage.user;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static ru.yandex.practicum.filmorate.util.Utils.getNextId;

@Slf4j
@Component
public class InMemoryUserStorage implements UserStorage {

    private final Map<Long, User> users = new HashMap<>();
    private final Map<Long, Set<Long>> friends = new HashMap<>();

    @Override
    public User create(User user) {
        user.setId(getNextId(users));
        users.put(user.getId(), user);
        friends.put(user.getId(), new HashSet<>());
        log.debug("Пользователь сохранен в хранилище: {}", user);
        return user;
    }

    @Override
    public User update(User user) {
        User storedUser = requireUser(user.getId());
        storedUser.setEmail(user.getEmail());
        storedUser.setLogin(user.getLogin());
        storedUser.setName(user.getName());
        storedUser.setBirthday(user.getBirthday());
        log.debug("Пользователь обновлен в хранилище: {}", storedUser);
        return storedUser;
    }

    @Override
    public User getById(Long id) {
        return requireUser(id);
    }

    @Override
    public Collection<User> findAll() {
        return users.values();
    }

    @Override
    public User delete(Long id) {
        User removedUser = users.remove(id);
        if (removedUser == null) {
            throw new NotFoundException("Пользователь с id=" + id + " не найден.");
        }
        friends.remove(id);
        for (Set<Long> friendIds : friends.values()) {
            friendIds.remove(id);
        }
        log.debug("Пользователь удален из хранилища: {}", removedUser);
        return removedUser;
    }

    @Override
    public void addFriend(Long userId, Long friendId) {
        requireUser(userId);
        requireUser(friendId);
        friends.get(userId).add(friendId);
        friends.get(friendId).add(userId);
        log.debug("Пользователи с id={} и id={} теперь друзья.", userId, friendId);
    }

    @Override
    public void removeFriend(Long userId, Long friendId) {
        requireUser(userId);
        requireUser(friendId);
        if (friends.get(userId).remove(friendId)) {
            friends.get(friendId).remove(userId);
            log.debug("Пользователи с id={} и id={} больше не друзья.", userId, friendId);
        } else {
            log.debug("Пользователи с id={} и id={} не являются друзьями - удалять нечего.", userId, friendId);
        }
    }

    @Override
    public Set<Long> getFriendIds(Long userId) {
        requireUser(userId);
        return friends.get(userId);
    }

    private User requireUser(Long id) {
        User user = users.get(id);
        if (user == null) {
            throw new NotFoundException("Пользователь с id=" + id + " не найден.");
        }
        return user;
    }
}