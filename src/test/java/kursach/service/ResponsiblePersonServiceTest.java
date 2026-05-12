package kursach.service;

import kursach.model.ResponsiblePerson;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ResponsiblePersonServiceTest extends AbstractServiceTest {

    @Test
    void createResponsiblePerson() {
        ResponsiblePerson person = createResponsiblePerson("Іван Петренко");
        assertNotNull(person.getId());
        assertEquals("Іван Петренко", person.getFullName());
    }

    @Test
    void updateResponsiblePerson() {
        ResponsiblePerson person = createResponsiblePerson("Іван Петренко");
        person.setDepartment("Новий підрозділ");

        ResponsiblePerson updated = responsiblePersonService.update(person);

        assertEquals("Новий підрозділ", updated.getDepartment());
    }

    @Test
    void rejectDeleteWhenResponsiblePersonLinkedToAsset() {
        var category = createCategory("Комп'ютери");
        var location = createLocation("Лабораторія");
        ResponsiblePerson person = createResponsiblePerson("Іван Петренко");
        createAsset(category, location, person, "INV-001", "Ноутбук",
                new BigDecimal("25000"), LocalDate.now().minusDays(5), null);

        ValidationException exception = assertThrows(ValidationException.class, () -> responsiblePersonService.deleteById(person.getId()));
        assertEquals("Відповідальна особа використовується в записах майна", exception.getMessage());
    }
}
