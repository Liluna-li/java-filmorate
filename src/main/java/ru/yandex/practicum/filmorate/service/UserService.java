package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class UserService {

    private final UserStorage userStorage;

    @Autowired
    public UserService(UserStorage userStorage) {
        this.userStorage = userStorage;
    }

    public User create(User user) {
        fillNameIfAbsent(user);
        User createdUser = userStorage.create(user);
        log.info("Создан пользователь: {}", createdUser);
        return createdUser;
    }

    public User update(User user) {
        if (user.getId() == null) {
            log.warn("Попытка обновления пользователя без ID.");
            throw new ValidationException("Требуется указать ID.");
        }
        fillNameIfAbsent(user);
        User updatedUser = userStorage.update(user);
        log.info("Обновлен пользователь: {}", updatedUser);
        return updatedUser;
    }

    public User getById(Long id) {
        return userStorage.getById(id);
    }

    public Collection<User> findAll() {
        return userStorage.findAll();
    }

    public void addFriend(Long userId, Long friendId) {
        userStorage.getById(userId);
        userStorage.getById(friendId);
        if (userId.equals(friendId)) {
            log.warn("Попытка пользователя с id={} добавить в друзья самого себя.", userId);
            throw new ValidationException("Пользователь не может добавить себя в друзья.");
        }
        userStorage.addFriend(userId, friendId);
        log.info("Пользователь с id={} добавил в друзья пользователя с id={}.", userId, friendId);
    }

    public void removeFriend(Long userId, Long friendId) {
        userStorage.getById(userId);
        userStorage.getById(friendId);
        userStorage.removeFriend(userId, friendId);
        log.info("Пользователь с id={} удалил из друзей пользователя с id={}.", userId, friendId);
    }

    public Collection<User> getFriends(Long userId) {
        List<User> friends = new ArrayList<>();
        for (Long friendId : userStorage.getFriendIds(userId)) {
            friends.add(userStorage.getById(friendId));
        }
        log.info("Получен список друзей пользователя с id={}.", userId);
        return friends;
    }

    public Collection<User> getCommonFriends(Long userId, Long otherId) {
        Set<Long> commonIds = new HashSet<>(userStorage.getFriendIds(userId));
        commonIds.retainAll(userStorage.getFriendIds(otherId));
        List<User> commonFriends = new ArrayList<>();
        for (Long friendId : commonIds) {
            commonFriends.add(userStorage.getById(friendId));
        }
        log.info("Получен список общих друзей пользователей с id={} и id={}.", userId, otherId);
        return commonFriends;
    }

    private void fillNameIfAbsent(User user) {
        if (user.getName() == null || user.getName().isBlank()) {
            user.setName(user.getLogin());
        }
    }
}