package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class CatalogDbStorage {
    private static final RowMapper<Genre> GENRE_MAPPER =
            (rs, row) -> new Genre(rs.getInt("id"), rs.getString("name"));
    private static final RowMapper<Mpa> MPA_MAPPER =
            (rs, row) -> new Mpa(rs.getInt("id"), rs.getString("name"));

    private final JdbcTemplate jdbc;

    public List<Genre> getGenres() {
        return jdbc.query("SELECT id, name FROM genres ORDER BY id", GENRE_MAPPER);
    }

    public Genre getGenre(int id) {
        return jdbc.query("SELECT id, name FROM genres WHERE id = ?", GENRE_MAPPER, id)
                .stream().findFirst().orElseThrow(() -> new NotFoundException("Жанр с id=" + id + " не найден."));
    }

    public List<Mpa> getRatings() {
        return jdbc.query("SELECT id, name FROM mpa ORDER BY id", MPA_MAPPER);
    }

    public Mpa getRating(int id) {
        return jdbc.query("SELECT id, name FROM mpa WHERE id = ?", MPA_MAPPER, id)
                .stream().findFirst().orElseThrow(() -> new NotFoundException("Рейтинг с id=" + id + " не найден."));
    }
}
