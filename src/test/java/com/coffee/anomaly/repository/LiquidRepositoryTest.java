package com.coffee.anomaly.repository;

import com.coffee.anomaly.entity.Liquid;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("dev")
class LiquidRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private LiquidRepository liquidRepository;

    @Test
    void findByNameIgnoreCase_ExactMatch() {
        Liquid liquid = Liquid.builder()
                .code(1)
                .name("Кава")
                .category("Напої")
                .fact("Факт про каву")
                .hint("Ранковий напій")
                .aliases("кофе")
                .build();
        entityManager.persist(liquid);
        entityManager.flush();

        Optional<Liquid> found = liquidRepository.findByNameIgnoreCase("Кава");
        assertTrue(found.isPresent());
        assertEquals("Кава", found.get().getName());
    }

    @Test
    void findByNameIgnoreCase_CaseInsensitive() {
        Liquid liquid = Liquid.builder()
                .code(1)
                .name("Кава")
                .category("Напої")
                .fact("Факт")
                .hint("Підказка")
                .aliases("")
                .build();
        entityManager.persist(liquid);
        entityManager.flush();

        Optional<Liquid> found = liquidRepository.findByNameIgnoreCase("КАВА");
        assertTrue(found.isPresent());
        assertEquals("Кава", found.get().getName());
    }

    @Test
    void findByNameIgnoreCase_NotFound() {
        Optional<Liquid> found = liquidRepository.findByNameIgnoreCase("НевідомаРечовина");
        assertFalse(found.isPresent());
    }

    @Test
    void searchByAlias_SingleAlias() {
        Liquid liquid = Liquid.builder()
                .code(1)
                .name("Кава")
                .category("Напої")
                .fact("Факт")
                .hint("Підказка")
                .aliases("кофе")
                .build();
        entityManager.persist(liquid);
        entityManager.flush();

        List<Liquid> found = liquidRepository.searchByAlias("кофе");
        assertEquals(1, found.size());
        assertEquals("Кава", found.get(0).getName());
    }

    @Test
    void searchByAlias_MultipleAliases() {
        Liquid liquid = Liquid.builder()
                .code(1)
                .name("Вода")
                .category("Напої")
                .fact("Факт")
                .hint("Підказка")
                .aliases("H2O|водичка")
                .build();
        entityManager.persist(liquid);
        entityManager.flush();

        List<Liquid> found1 = liquidRepository.searchByAlias("H2O");
        assertEquals(1, found1.size());
        assertEquals("Вода", found1.get(0).getName());

        List<Liquid> found2 = liquidRepository.searchByAlias("водичка");
        assertEquals(1, found2.size());
        assertEquals("Вода", found2.get(0).getName());
    }

    @Test
    void searchByAlias_NoMatch() {
        Liquid liquid = Liquid.builder()
                .code(1)
                .name("Кава")
                .category("Напої")
                .fact("Факт")
                .hint("Підказка")
                .aliases("кофе")
                .build();
        entityManager.persist(liquid);
        entityManager.flush();

        List<Liquid> found = liquidRepository.searchByAlias("чай");
        assertTrue(found.isEmpty());
    }

    @Test
    void searchByAlias_EmptyAliases() {
        Liquid liquid = Liquid.builder()
                .code(1)
                .name("Кава")
                .category("Напої")
                .fact("Факт")
                .hint("Підказка")
                .aliases("")
                .build();
        entityManager.persist(liquid);
        entityManager.flush();

        List<Liquid> found = liquidRepository.searchByAlias("кава");
        assertTrue(found.isEmpty());
    }

    @Test
    void searchByAlias_PartialMatchNotFound() {
        Liquid liquid = Liquid.builder()
                .code(1)
                .name("Кава")
                .category("Напої")
                .fact("Факт")
                .hint("Підказка")
                .aliases("кофе")
                .build();
        entityManager.persist(liquid);
        entityManager.flush();

        // searchByAlias шукає точний токен, не substring
        List<Liquid> found = liquidRepository.searchByAlias("коф");
        assertTrue(found.isEmpty());
    }

    @Test
    void searchByAlias_CaseInsensitive() {
        Liquid liquid = Liquid.builder()
                .code(1)
                .name("Вода")
                .category("Напої")
                .fact("Факт")
                .hint("Підказка")
                .aliases("H2O")
                .build();
        entityManager.persist(liquid);
        entityManager.flush();

        // searchByAlias uses LOWER() so it's case-insensitive
        List<Liquid> found = liquidRepository.searchByAlias("h2o");
        assertEquals(1, found.size());
        assertEquals("Вода", found.get(0).getName());
    }

    @Test
    void countAll() {
        Liquid l1 = Liquid.builder().code(1).name("Кава").category("Напої").fact("F").hint("H").aliases("").build();
        Liquid l2 = Liquid.builder().code(2).name("Чай").category("Напої").fact("F").hint("H").aliases("").build();
        entityManager.persist(l1);
        entityManager.persist(l2);
        entityManager.flush();

        long count = liquidRepository.count();
        assertEquals(2, count);
    }
}
