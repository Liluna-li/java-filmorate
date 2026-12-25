package ru.yandex.practicum.filmorate.storage.film;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static ru.yandex.practicum.filmorate.util.Utils.getNextId;

@Slf4j
@Component
public class InMemoryFilmStorage implements FilmStorage {

    private final Map<Long, Film> films = new HashMap<>();
    private final Map<Long, Set<Long>> likes = new HashMap<>();

    @Override
    public Film create(Film film) {
        film.setId(getNextId(films));
        films.put(film.getId(), film);
        likes.put(film.getId(), new HashSet<>());
        log.debug("Фильм сохранен в хранилище: {}", film);
        return film;
    }

    @Override
    public Film update(Film film) {
        Film storedFilm = requireFilm(film.getId());
        storedFilm.setName(film.getName());
        storedFilm.setDescription(film.getDescription());
        storedFilm.setMpa(film.getMpa());
        storedFilm.setGenres(film.getGenres());
        storedFilm.setDuration(film.getDuration());
        storedFilm.setReleaseDate(film.getReleaseDate());
        log.debug("Фильм обновлен в хранилище: {}", storedFilm);
        return storedFilm;
    }

    @Override
    public Film getById(Long id) {
        return requireFilm(id);
    }

    @Override
    public Collection<Film> findAll() {
        return films.values();
    }

    @Override
    public Collection<Film> getPopular(int count) {
        return films.values().stream()
                .sorted(Comparator.comparingInt((Film film) -> likes.get(film.getId()).size())
                        .reversed().thenComparing(Film::getId))
                .limit(count)
                .toList();
    }

    @Override
    public Film delete(Long id) {
        Film removedFilm = films.remove(id);
        if (removedFilm == null) {
            throw new NotFoundException("Фильм с id=" + id + " не найден.");
        }
        likes.remove(id);
        log.debug("Фильм удален из хранилища: {}", removedFilm);
        return removedFilm;
    }

    @Override
    public void addLike(Long filmId, Long userId) {
        requireFilm(filmId);
        likes.get(filmId).add(userId);
        log.debug("Пользователь с id={} поставил лайк фильму с id={}.", userId, filmId);
    }

    @Override
    public void removeLike(Long filmId, Long userId) {
        requireFilm(filmId);
        boolean removed = likes.get(filmId).remove(userId);
        if (!removed) {
            throw new NotFoundException("Лайк пользователя с id=" + userId + " фильму с id=" + filmId + " не найден.");
        }
        log.debug("Пользователь с id={} удалил лайк фильму с id={}.", userId, filmId);
    }

    @Override
    public Set<Long> getLikeUserIds(Long filmId) {
        requireFilm(filmId);
        return likes.get(filmId);
    }

    private Film requireFilm(Long id) {
        Film film = films.get(id);
        if (film == null) {
            throw new NotFoundException("Фильм с id=" + id + " не найден.");
        }
        return film;
    }
}
