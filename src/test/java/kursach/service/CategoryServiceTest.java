package kursach.service;

import kursach.model.Category;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoryServiceTest extends AbstractServiceTest {

    @Test
    void createCategory() {
        Category category = createCategory("Комп'ютери");
        assertNotNull(category.getId());
        assertEquals("Комп'ютери", category.getName());
    }

    @Test
    void updateCategory() {
        Category category = createCategory("Комп'ютери");
        category.setName("Оновлені комп'ютери");

        Category updated = categoryService.update(category);

        assertEquals("Оновлені комп'ютери", updated.getName());
    }

    @Test
    void rejectDeleteWhenCategoryLinkedToAsset() {
        Category category = createCategory("Комп'ютери");
        createAsset(category, createLocation("Лабораторія"), createResponsiblePerson("Іван Петренко"),
                "INV-001", "Ноутбук", new BigDecimal("25000"), LocalDate.now().minusDays(5), null);

        ValidationException exception = assertThrows(ValidationException.class, () -> categoryService.deleteById(category.getId()));
        assertEquals("Категорія використовується в записах майна", exception.getMessage());
    }

    @Test
    void rejectDeleteWhenCategoryHasChildren() {
        Category parent = createCategory("Комп'ютери");
        createChildCategory(parent, "Ноутбуки");

        ValidationException exception = assertThrows(ValidationException.class, () -> categoryService.deleteById(parent.getId()));
        assertEquals("Категорія має дочірні елементи", exception.getMessage());
    }

    @Test
    void parentIdWorksCorrectly() {
        Category parent = createCategory("Комп'ютери");
        Category child = createChildCategory(parent, "Ноутбуки");

        List<Category> categories = categoryService.findAll();
        assertTrue(categories.stream().anyMatch(item -> item.getId().equals(child.getId()) && parent.getId().equals(item.getParentId())));
    }
}
