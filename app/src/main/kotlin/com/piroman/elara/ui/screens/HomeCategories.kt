package com.piroman.elara.ui.screens

/**
 * Browse categories shown on Home (and reusable by Search).
 *
 * **There is no category feed behind these.** Probed live 2026-09-21:
 * `content.getBrowseCategories`, `content.getGenres`, `content.getMoods`,
 * `content.getLanguages`, `content.getRadio` and `content.getCities` all answer
 * `{"error":{"code":"INPUT_INVALID","msg":"... is not supported"}}`, so there is
 * nothing to fetch. A tile therefore runs a *search* for its own name — real
 * results and real playback, but the list of names is ours rather than the
 * service's editorial team. That is written here, at the data, because the next
 * person to touch this will otherwise assume a feed was simply missed.
 *
 * Deliberately broad queries. A narrow one ("Arijit Singh") would read as an
 * artist row and belong somewhere else.
 */
internal val HomeCategories: List<String> = listOf(
    "Romance",
    "Party",
    "Workout",
    "Chill",
    "Devotional",
    "Hip-Hop",
    "Retro",
    "Sad Songs"
)
