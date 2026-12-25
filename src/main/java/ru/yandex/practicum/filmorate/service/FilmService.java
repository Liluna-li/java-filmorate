package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
public class FilmService {

    private static final LocalDate EARLIEST_RELEASE_DATE = LocalDate.of(1895, 12, 28);

    private final FilmStorage filmStorage;
    private final UserStorage userStorage;

    @Autowired
    public FilmService(FilmStorage filmStorage, UserStorage userStorage) {
        this.filmStorage = filmStorage;
        this.userStorage = userStorage;
    }

    public Film create(Film film) {
        validateReleaseDate(film);
        Film createdFilm = filmStorage.create(film);
        log.info("Создан фильм: {}", createdFilm);
        return createdFilm;
    }

    public Film update(Film film) {
        if (film.getId() == null) {
            log.warn("Попытка обновления фильма без ID.");
            throw new ValidationException("Требуется указать ID.");
        }
        validateReleaseDate(film);
        Film updatedFilm = filmStorage.update(film);
        log.info("Обновлен фильм: {}", updatedFilm);
        return updatedFilm;
    }

    public Film getById(Long id) {
        return filmStorage.getById(id);
    }

    public Collection<Film> findAll() {
        return filmStorage.findAll();
    }

    public void addLike(Long filmId, Long userId) {
        filmStorage.getById(filmId);
        userStorage.getById(userId);
        filmStorage.addLike(filmId, userId);
        log.info("Пользователь с id={} поставил лайк фильму с id={}.", userId, filmId);
    }

    public void removeLike(Long filmId, Long userId) {
        filmStorage.getById(filmId);
        userStorage.getById(userId);
        filmStorage.removeLike(filmId, userId);
        log.info("Пользователь с id={} удалил лайк фильму с id={}.", userId, filmId);
    }

    public Collection<Film> getPopular(int count) {
        if (count <= 0) {
            log.warn("Некорректное значение параметра count: {}.", count);
            throw new ValidationException("Значение параметра count должно быть положительным.");
        }
        List<Film> popularFilms = filmStorage.findAll().stream()
                .sorted(Comparator.comparingInt((Film film) -> filmStorage.getLikeUserIds(film.getId()).size())
                        .reversed()
                        .thenComparing(Film::getId))
                .limit(count)
                .toList();
        log.info("Получен список {} наиболее популярных фильмов.", count);
        return popularFilms;
    }

    private void validateReleaseDate(Film film) {
        if (film.getReleaseDate() != null && film.getReleaseDate().isBefore(EARLIEST_RELEASE_DATE)) {
            log.warn("Некорректная дата релиза фильма: {}.", film.getReleaseDate());
            throw new ValidationException("Дата релиза не должна быть ранее 28 декабря 1895 года.");
        }
    }
}