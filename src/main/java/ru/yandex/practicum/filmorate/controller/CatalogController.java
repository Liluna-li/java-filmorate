package ru.yandex.practicum.filmorate.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;
import ru.yandex.practicum.filmorate.storage.CatalogDbStorage;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogDbStorage catalog;

    @GetMapping("/genres")
    public List<Genre> getGenres() {
        return catalog.getGenres();
    }

    @GetMapping("/genres/{id}")
    public Genre getGenre(@PathVariable int id) {
        return catalog.getGenre(id);
    }

    @GetMapping("/mpa")
    public List<Mpa> getRatings() {
        return catalog.getRatings();
    }

    @GetMapping("/mpa/{id}")
    public Mpa getRating(@PathVariable int id) {
        return catalog.getRating(id);
    }
}
