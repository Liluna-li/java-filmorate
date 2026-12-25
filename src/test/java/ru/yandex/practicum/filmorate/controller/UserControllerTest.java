package ru.yandex.practicum.filmorate.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.model.User;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private User validUser() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setLogin("login");
        user.setName("Имя");
        user.setBirthday(LocalDate.of(2000, 1, 1));
        return user;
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
    void createValidUserReturns200() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("user@example.com"));
    }

    @Test
    void createUserWithEmptyEmailReturns400() throws Exception {
        User user = validUser();
        user.setEmail("");
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createUserWithInvalidEmailReturns400() throws Exception {
        User user = validUser();
        user.setEmail("invalid");
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createUserWithLoginWithSpaceReturns400() throws Exception {
        User user = validUser();
        user.setLogin("dolore ullamco");
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createUserWithFutureBirthdayReturns400() throws Exception {
        User user = validUser();
        user.setBirthday(LocalDate.now().plusDays(1));
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createUserWithEmptyNameUsesLogin() throws Exception {
        User user = validUser();
        user.setName("");
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("login"));
    }

    @Test
    void updateUserWithUnknownIdReturns404() throws Exception {
        User user = validUser();
        user.setId(999L);
        mockMvc.perform(put("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getUserByIdReturns200() throws Exception {
        long id = createUser("userForGet");
        mockMvc.perform(get("/users/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) id))
                .andExpect(jsonPath("$.login").value("userForGet"));
    }

    @Test
    void getUserByUnknownIdReturns404() throws Exception {
        mockMvc.perform(get("/users/{id}", 999999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void friendshipBecomesMutualAfterReverseRequest() throws Exception {
        long firstId = createUser("friendOne");
        long secondId = createUser("friendTwo");
        mockMvc.perform(put("/users/{id}/friends/{friendId}", firstId, secondId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/users/{id}/friends", firstId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value((int) secondId));
        mockMvc.perform(get("/users/{id}/friends", secondId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(put("/users/{id}/friends/{friendId}", secondId, firstId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/users/{id}/friends", secondId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value((int) firstId));
    }

    @Test
    void addSelfAsFriendReturns400() throws Exception {
        long id = createUser("selfFriend");
        mockMvc.perform(put("/users/{id}/friends/{friendId}", id, id))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addUnknownFriendReturns404() throws Exception {
        long id = createUser("friendOwner");
        mockMvc.perform(put("/users/{id}/friends/{friendId}", id, 999999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void removeFriendReturns200() throws Exception {
        long firstId = createUser("removeFriendOne");
        long secondId = createUser("removeFriendTwo");
        mockMvc.perform(put("/users/{id}/friends/{friendId}", firstId, secondId))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/users/{id}/friends/{friendId}", firstId, secondId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/users/{id}/friends", firstId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/users/{id}/friends", secondId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void removeNonExistentFriendshipReturns200() throws Exception {
        long firstId = createUser("strangersOne");
        long secondId = createUser("strangersTwo");
        mockMvc.perform(delete("/users/{id}/friends/{friendId}", firstId, secondId))
                .andExpect(status().isOk());
    }

    @Test
    void removeFriendWithUnknownFriendReturns404() throws Exception {
        long id = createUser("removeOrphanOwner");
        mockMvc.perform(delete("/users/{id}/friends/{friendId}", id, 999999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void getCommonFriendsReturnsMutualFriend() throws Exception {
        long firstId = createUser("commonOne");
        long secondId = createUser("commonTwo");
        long mutualId = createUser("commonMutual");
        mockMvc.perform(put("/users/{id}/friends/{friendId}", firstId, mutualId))
                .andExpect(status().isOk());
        mockMvc.perform(put("/users/{id}/friends/{friendId}", secondId, mutualId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/users/{id}/friends/common/{otherId}", firstId, secondId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) mutualId)));
    }

    @Test
    void getCommonFriendsWithoutMutualFriendsReturnsEmptyList() throws Exception {
        long firstId = createUser("noCommonOne");
        long secondId = createUser("noCommonTwo");
        mockMvc.perform(get("/users/{id}/friends/common/{otherId}", firstId, secondId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
