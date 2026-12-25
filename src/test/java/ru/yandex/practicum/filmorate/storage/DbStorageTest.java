package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.film.FilmDbStorage;
import ru.yandex.practicum.filmorate.storage.user.UserDbStorage;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@JdbcTest
@AutoConfigureTestDatabase
@Import({UserDbStorage.class, FilmDbStorage.class, CatalogDbStorage.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class DbStorageTest {
    private final UserDbStorage users;
    private final FilmDbStorage films;
    private final CatalogDbStorage catalog;

    @Test
    void userRoundTrip() {
        User user = createUser("anna");
        assertThat(users.getById(user.getId())).isEqualTo(user);
        user.setName("Анна");
        user.setBirthday(null);
        users.update(user);
        assertThat(users.findAll()).containsExactly(user);
        assertThat(users.delete(user.getId())).isEqualTo(user);
        assertThatThrownBy(() -> users.getById(user.getId())).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> users.update(user)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void friendshipIsDirectedAndCanBeConfirmed() {
        User first = createUser("first");
        User second = createUser("second");
        Long a = first.getId();
        Long b = second.getId();
        users.addFriend(a, b);
        users.addFriend(a, b);
        assertThat(users.getFriendIds(a)).containsExactly(b);
        assertThat(users.getFriends(b)).isEmpty();
        users.addFriend(b, a);
        assertThat(users.getFriends(b)).containsExactly(first);
        users.removeFriend(a, b);
        assertThat(users.getFriends(a)).isEmpty();
        assertThat(users.getFriends(b)).containsExactly(first);
        users.delete(a);
        assertThat(users.getFriendIds(b)).isEmpty();
    }

    @Test
    void commonFriendsRequireTwoOutgoingRequests() {
        Long a = createUser("a").getId();
        Long b = createUser("b").getId();
        User common = createUser("common");
        users.addFriend(a, common.getId());
        users.addFriend(common.getId(), b);
        assertThat(users.getCommonFriends(a, b)).isEmpty();
        users.addFriend(b, common.getId());
        assertThat(users.getCommonFriends(a, b)).containsExactly(common);
    }

    @Test
    void filmRoundTripReplacesGenresAndRating() {
        Film film = createFilm("Первый", List.of(new Genre(2, null), new Genre(1, null), new Genre(2, null)));
        assertThat(film.getGenres()).containsExactly(new Genre(1, "Комедия"), new Genre(2, "Драма"));
        assertThat(film.getMpa()).isEqualTo(new Mpa(1, "G"));
        assertThat(films.getById(film.getId())).isEqualTo(film);
        film.setName("Новое название");
        film.setGenres(List.of());
        film.setMpa(new Mpa(3, "PG-13"));
        assertThat(films.update(film)).isEqualTo(film);
        assertThat(films.findAll()).containsExactly(film);
        assertThat(films.delete(film.getId())).isEqualTo(film);
        assertThatThrownBy(() -> films.getById(film.getId())).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> films.update(film)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void popularityCountsEachLikeOnceAndLimitsWholeFilms() {
        Film first = createFilm("Первый", List.of());
        Film second = createFilm("Второй", List.of(new Genre(1, null), new Genre(2, null)));
        Long user = createUser("fan").getId();
        films.addLike(second.getId(), user);
        films.addLike(second.getId(), user);
        assertThat(films.getLikeUserIds(second.getId())).containsExactly(user);
        assertThat(films.getPopular(1)).containsExactly(second);
        films.removeLike(second.getId(), user);
        assertThat(films.getPopular(10)).containsExactly(first, second);
        assertThatThrownBy(() -> films.removeLike(second.getId(), user)).isInstanceOf(NotFoundException.class);
        films.addLike(second.getId(), user);
        users.delete(user);
        assertThat(films.getLikeUserIds(second.getId())).isEmpty();
    }

    @Test
    void catalogContainsSeededValues() {
        assertThat(catalog.getRatings()).extracting(Mpa::getName).containsExactly("G", "PG", "PG-13", "R", "NC-17");
        assertThat(catalog.getRating(5)).isEqualTo(new Mpa(5, "NC-17"));
        assertThat(catalog.getGenres()).extracting(Genre::getId).containsExactly(1, 2, 3, 4, 5, 6);
        assertThat(catalog.getGenre(1)).isEqualTo(new Genre(1, "Комедия"));
        assertThatThrownBy(() -> catalog.getGenre(99)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> catalog.getRating(99)).isInstanceOf(NotFoundException.class);
    }

    private User createUser(String login) {
        User user = new User();
        user.setEmail(login + "@example.org");
        user.setLogin(login);
        user.setName(login);
        user.setBirthday(LocalDate.of(2000, 1, 1));
        return users.create(user);
    }

    private Film createFilm(String name, List<Genre> genres) {
        Film film = new Film();
        film.setName(name);
        film.setReleaseDate(LocalDate.of(2001, 2, 3));
        film.setDuration(90);
        film.setGenres(genres);
        film.setMpa(new Mpa(1, null));
        return films.create(film);
    }
}
