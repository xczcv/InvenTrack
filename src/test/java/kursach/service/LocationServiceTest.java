package kursach.service;

import kursach.model.Location;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LocationServiceTest extends AbstractServiceTest {

    @Test
    void createLocation() {
        Location location = createLocation("Лабораторія");
        assertNotNull(location.getId());
        assertEquals("Лабораторія", location.getName());
    }

    @Test
    void updateLocation() {
        Location location = createLocation("Лабораторія");
        location.setBuilding("Корпус B");

        Location updated = locationService.update(location);

        assertEquals("Корпус B", updated.getBuilding());
    }

    @Test
    void rejectDeleteWhenLocationLinkedToAsset() {
        var category = createCategory("Комп'ютери");
        Location location = createLocation("Лабораторія");
        var person = createResponsiblePerson("Іван Петренко");
        createAsset(category, location, person, "INV-001", "Ноутбук",
                new BigDecimal("25000"), LocalDate.now().minusDays(5), null);

        ValidationException exception = assertThrows(ValidationException.class, () -> locationService.deleteById(location.getId()));
        assertEquals("Приміщення використовується в записах майна", exception.getMessage());
    }
}
