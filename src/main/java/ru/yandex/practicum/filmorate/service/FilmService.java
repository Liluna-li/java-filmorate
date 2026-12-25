package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.storage.CatalogDbStorage;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Slf4j
@Service
public class FilmService {

    private static final LocalDate EARLIEST_RELEASE_DATE = LocalDate.of(1895, 12, 28);

    private final FilmStorage filmStorage;
    private final UserStorage userStorage;
    private final CatalogDbStorage catalog;

    public FilmService(@Qualifier("filmDbStorage") FilmStorage filmStorage,
                       @Qualifier("userDbStorage") UserStorage userStorage,
                       CatalogDbStorage catalog) {
        this.filmStorage = filmStorage;
        this.userStorage = userStorage;
        this.catalog = catalog;
    }

    public Film create(Film film) {
        validateFilm(film);
        Film createdFilm = filmStorage.create(film);
        log.info("Создан фильм: {}", createdFilm);
        return createdFilm;
    }

    public Film update(Film film) {
        if (film.getId() == null) {
            log.warn("Попытка обновления фильма без ID.");
            throw new ValidationException("Требуется указать ID.");
        }
        validateFilm(film);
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
        return filmStorage.getPopular(count);
    }

    private void validateFilm(Film film) {
        if (film.getReleaseDate() != null && film.getReleaseDate().isBefore(EARLIEST_RELEASE_DATE)) {
            log.warn("Некорректная дата релиза фильма: {}.", film.getReleaseDate());
            throw new ValidationException("Дата релиза не должна быть ранее 28 декабря 1895 года.");
        }
        catalog.getRating(film.getMpa().getId());
        if (!film.getGenres().isEmpty()) {
            List<Integer> ids = catalog.getGenres().stream().map(Genre::getId).toList();
            for (Genre genre : film.getGenres()) {
                if (!ids.contains(genre.getId())) {
                    throw new NotFoundException("Жанр с id=" + genre.getId() + " не найден.");
                }
            }
        }
    }
}