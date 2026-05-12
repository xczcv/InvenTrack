package kursach.service;

import kursach.model.AssetFilter;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationServiceTest extends AbstractServiceTest {

    @Test
    void rejectNegativeFilterPrice() {
        AssetFilter filter = new AssetFilter();
        filter.setMinPrice(new BigDecimal("-1"));

        ValidationException exception = assertThrows(ValidationException.class, () -> validationService.validateAssetFilter(filter));
        assertEquals("Вартість не може бути від'ємною", exception.getMessage());
    }

    @Test
    void rejectInvalidReportDateRange() {
        ValidationException exception = assertThrows(ValidationException.class,
                () -> validationService.validateReportPeriod(LocalDate.now(), LocalDate.now().minusDays(1)));
        assertEquals("Початкова дата перевищує кінцеву дату", exception.getMessage());
    }
}
