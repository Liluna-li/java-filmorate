package ru.yandex.practicum.filmorate.storage.film;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Repository
public class FilmDbStorage implements FilmStorage {
    private static final String SELECT_FILMS = """
            SELECT f.*, m.name AS mpa_name, g.id AS genre_id, g.name AS genre_name
            FROM films f
            JOIN mpa m ON m.id = f.mpa_id
            LEFT JOIN film_genres fg ON fg.film_id = f.id
            LEFT JOIN genres g ON g.id = fg.genre_id
            """;

    private final JdbcTemplate jdbc;
    private final SimpleJdbcInsert insert;

    public FilmDbStorage(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        insert = new SimpleJdbcInsert(jdbc).withTableName("films")
                .usingColumns("name", "description", "release_date", "duration", "mpa_id")
                .usingGeneratedKeyColumns("id");
    }

    @Override
    @Transactional
    public Film create(Film film) {
        MapSqlParameterSource values = new MapSqlParameterSource()
                .addValue("name", film.getName())
                .addValue("description", film.getDescription())
                .addValue("release_date", film.getReleaseDate())
                .addValue("duration", film.getDuration())
                .addValue("mpa_id", film.getMpa().getId());
        long id = insert.executeAndReturnKey(values).longValue();
        saveGenres(id, film.getGenres());
        return getById(id);
    }

    @Override
    @Transactional
    public Film update(Film film) {
        int updated = jdbc.update("""
                UPDATE films SET name = ?, description = ?, release_date = ?, duration = ?, mpa_id = ?
                WHERE id = ?
                """, film.getName(), film.getDescription(), film.getReleaseDate(), film.getDuration(),
                film.getMpa().getId(), film.getId());
        if (updated == 0) {
            throw missing(film.getId());
        }
        jdbc.update("DELETE FROM film_genres WHERE film_id = ?", film.getId());
        saveGenres(film.getId(), film.getGenres());
        return getById(film.getId());
    }

    private void saveGenres(long filmId, List<Genre> genres) {
        List<Object[]> rows = genres.stream().map(Genre::getId).distinct()
                .map(id -> new Object[]{filmId, id}).toList();
        if (!rows.isEmpty()) {
            jdbc.batchUpdate("INSERT INTO film_genres (film_id, genre_id) VALUES (?, ?)", rows);
        }
    }

    @Override
    public Film getById(Long id) {
        return jdbc.query(SELECT_FILMS + "WHERE f.id = ? ORDER BY g.id", this::readFilms, id)
                .stream().findFirst().orElseThrow(() -> missing(id));
    }

    @Override
    public List<Film> findAll() {
        return jdbc.query(SELECT_FILMS + "ORDER BY f.id, g.id", this::readFilms);
    }

    @Override
    public List<Film> getPopular(int count) {
        return jdbc.query(SELECT_FILMS + """
                JOIN (
                    SELECT film.id, COUNT(l.user_id) AS like_count
                    FROM films film LEFT JOIN film_likes l ON l.film_id = film.id
                    GROUP BY film.id
                    ORDER BY like_count DESC, film.id
                    LIMIT ?
                ) popular ON popular.id = f.id
                ORDER BY popular.like_count DESC, f.id, g.id
                """, this::readFilms, count);
    }

    private List<Film> readFilms(ResultSet rs) throws SQLException {
        List<Film> films = new ArrayList<>();
        Film film = null;
        while (rs.next()) {
            long id = rs.getLong("id");
            if (film == null || film.getId() != id) {
                film = new Film();
                film.setId(id);
                film.setName(rs.getString("name"));
                film.setDescription(rs.getString("description"));
                film.setReleaseDate(rs.getObject("release_date", LocalDate.class));
                film.setDuration(rs.getLong("duration"));
                film.setMpa(new Mpa(rs.getInt("mpa_id"), rs.getString("mpa_name")));
                films.add(film);
            }
            Integer genreId = rs.getObject("genre_id", Integer.class);
            if (genreId != null) {
                film.getGenres().add(new Genre(genreId, rs.getString("genre_name")));
            }
        }
        return films;
    }

    @Override
    @Transactional
    public Film delete(Long id) {
        Film film = getById(id);
        jdbc.update("DELETE FROM films WHERE id = ?", id);
        return film;
    }

    @Override
    public void addLike(Long filmId, Long userId) {
        jdbc.update("MERGE INTO film_likes (film_id, user_id) KEY (film_id, user_id) VALUES (?, ?)",
                filmId, userId);
    }

    @Override
    public void removeLike(Long filmId, Long userId) {
        if (jdbc.update("DELETE FROM film_likes WHERE film_id = ? AND user_id = ?", filmId, userId) == 0) {
            throw new NotFoundException("Лайк пользователя с id=" + userId + " фильму с id=" + filmId + " не найден.");
        }
    }

    @Override
    public Set<Long> getLikeUserIds(Long filmId) {
        getById(filmId);
        return new HashSet<>(jdbc.queryForList(
                "SELECT user_id FROM film_likes WHERE film_id = ?", Long.class, filmId));
    }

    private NotFoundException missing(Long id) {
        return new NotFoundException("Фильм с id=" + id + " не найден.");
    }
}
