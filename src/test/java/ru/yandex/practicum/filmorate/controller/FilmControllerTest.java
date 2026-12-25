package ru.yandex.practicum.filmorate.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;
import ru.yandex.practicum.filmorate.model.User;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FilmControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private Film validFilm() {
        Film film = new Film();
        film.setName("Фильм");
        film.setDescription("Описание");
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        film.setDuration(100);
        film.setMpa(new Mpa(1, null));
        return film;
    }

    private User validUser() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setLogin("login");
        user.setName("Имя");
        user.setBirthday(LocalDate.of(2000, 1, 1));
        return user;
    }

    private long createFilm(String name) throws Exception {
        Film film = validFilm();
        film.setName(name);
        MvcResult result = mockMvc.perform(post("/films")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(film)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .get("id")
                .asLong();
    }

    private long createUser(String login) throws Exception {
        User user = validUser();
        user.setLogin(login);
        user.setEmail(login + "@example.com");
        user.setName("Имя " + login);
        MvcResult result = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .get("id")
                .asLong();
    }

    @Test
    void createValidFilmReturns200() throws Exception {
        mockMvc.perform(post("/films")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validFilm())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Фильм"))
                .andExpect(jsonPath("$.mpa.name").value("G"))
                .andExpect(jsonPath("$.genres", hasSize(0)));
    }

    @Test
    void createFilmWithUnknownRatingReturns404() throws Exception {
        Film film = validFilm();
        film.setMpa(new Mpa(10, null));
        mockMvc.perform(post("/films").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(film)))
                .andExpect(status().isNotFound());
    }

    @Test
    void createFilmWithUnknownGenreReturns404() throws Exception {
        Film film = validFilm();
        film.setMpa(new Mpa(5, null));
        film.setGenres(List.of(new Genre(500, null)));
        mockMvc.perform(post("/films").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(film)))
                .andExpect(status().isNotFound());
    }

    @Test
    void createFilmWithBlankNameReturns400() throws Exception {
        Film film = validFilm();
        film.setName(" ");
        mockMvc.perform(post("/films")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(film)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createFilmWithLongDescriptionReturns400() throws Exception {
        Film film = validFilm();
        film.setDescription("a".repeat(201));
        mockMvc.perform(post("/films")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(film)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createFilmWithEarlyReleaseDateReturns400() throws Exception {
        Film film = validFilm();
        film.setReleaseDate(LocalDate.of(1895, 12, 27));
        mockMvc.perform(post("/films")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(film)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createFilmWithNonPositiveDurationReturns400() throws Exception {
        Film film = validFilm();
        film.setDuration(0);
        mockMvc.perform(post("/films")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(film)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createFilmWithEmptyBodyReturns400() throws Exception {
        mockMvc.perform(post("/films")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateFilmWithUnknownIdReturns404() throws Exception {
        Film film = validFilm();
        film.setId(999L);
        mockMvc.perform(put("/films")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(film)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getFilmByIdReturns200() throws Exception {
        long id = createFilm("Фильм для GET");
        mockMvc.perform(get("/films/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) id))
                .andExpect(jsonPath("$.name").value("Фильм для GET"));
    }

    @Test
    void getFilmByUnknownIdReturns404() throws Exception {
        mockMvc.perform(get("/films/{id}", 999999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void addLikeReturns200AndIsIdempotent() throws Exception {
        long filmId = createFilm("Лайкнутый фильм");
        long userId = createUser("liker");
        mockMvc.perform(put("/films/{id}/like/{userId}", filmId, userId))
                .andExpect(status().isOk());
        mockMvc.perform(put("/films/{id}/like/{userId}", filmId, userId))
                .andExpect(status().isOk());
    }

    @Test
    void addLikeToUnknownFilmReturns404() throws Exception {
        long userId = createUser("likerWithoutFilm");
        mockMvc.perform(put("/films/{id}/like/{userId}", 999999L, userId))
                .andExpect(status().isNotFound());
    }

    @Test
    void addLikeByUnknownUserReturns404() throws Exception {
        long filmId = createFilm("Фильм без лайков");
        mockMvc.perform(put("/films/{id}/like/{userId}", filmId, 999999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void removeLikeReturns200Then404() throws Exception {
        long filmId = createFilm("Фильм со снятым лайком");
        long userId = createUser("unliker");
        mockMvc.perform(put("/films/{id}/like/{userId}", filmId, userId))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/films/{id}/like/{userId}", filmId, userId))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/films/{id}/like/{userId}", filmId, userId))
                .andExpect(status().isNotFound());
    }

    @Test
    void popularReturnsFilmsSortedByLikesCount() throws Exception {
        long mostLikedFilmId = createFilm("Самый популярный фильм");
        long lessLikedFilmId = createFilm("Менее популярный фильм");
        long firstUserId = createUser("firstLiker");
        long secondUserId = createUser("secondLiker");
        mockMvc.perform(put("/films/{id}/like/{userId}", mostLikedFilmId, firstUserId))
                .andExpect(status().isOk());
        mockMvc.perform(put("/films/{id}/like/{userId}", mostLikedFilmId, secondUserId))
                .andExpect(status().isOk());
        mockMvc.perform(put("/films/{id}/like/{userId}", lessLikedFilmId, firstUserId))
                .andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get("/films/popular")
                        .param("count", "100"))
                .andExpect(status().isOk())
                .andReturn();
        String response = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<Film> popular = objectMapper.readValue(response, new TypeReference<>() {
        });

        assertThat(indexOf(popular, mostLikedFilmId))
                .isLessThan(indexOf(popular, lessLikedFilmId));
    }

    @Test
    void popularWithoutCountReturnsAtMostTenFilms() throws Exception {
        mockMvc.perform(get("/films/popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(lessThanOrEqualTo(10))));
    }

    @Test
    void popularWithNegativeCountReturns400() throws Exception {
        mockMvc.perform(get("/films/popular")
                        .param("count", "-1"))
                .andExpect(status().isBadRequest());
    }

    private int indexOf(List<Film> films, long id) {
        for (int i = 0; i < films.size(); i++) {
            if (films.get(i).getId() == id) {
                return i;
            }
        }
        return -1;
    }
}