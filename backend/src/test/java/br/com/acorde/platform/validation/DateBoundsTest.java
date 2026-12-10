package br.com.acorde.platform.validation;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.com.acorde.platform.errors.ApiException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class DateBoundsTest {
    @Test
    void allowsMultiYearGoalsUpToTwentyYears() {
        LocalDate baseStart = LocalDate.of(2025, 1, 1);
        LocalDate baseEnd = LocalDate.of(2025, 12, 31);
        assertDoesNotThrow(() -> DateBounds.validateGoalDates(baseStart, baseEnd, LocalDate.now().plusYears(10)));
        assertDoesNotThrow(() -> DateBounds.validateGoalDates(baseStart, baseEnd, DateBounds.maxPlanningDate()));
        assertDoesNotThrow(() -> DateBounds.validateGoalDates(baseStart, baseEnd, baseEnd));
    }

    @Test
    void rejectsExtremeFutureOrHistoricalDatesInGoalsAndActions() {
        LocalDate baseStart = LocalDate.of(2025, 1, 1);
        LocalDate baseEnd = LocalDate.of(2025, 12, 31);

        assertThrows(ApiException.class, () -> DateBounds.validateGoalDates(baseStart, baseEnd, LocalDate.now().plusYears(100)));
        assertThrows(ApiException.class, () -> DateBounds.validateGoalDates(baseStart, baseEnd, DateBounds.maxPlanningDate().plusDays(1)));
        assertThrows(ApiException.class, () -> DateBounds.validateGoalDates(LocalDate.of(1999, 12, 31), baseEnd, LocalDate.now().plusYears(5)));
        assertThrows(ApiException.class, () -> DateBounds.validateGoalDates(baseStart, baseEnd, LocalDate.of(2025, 6, 30)));
        assertThrows(ApiException.class, () -> DateBounds.validateActionDueDate(LocalDate.now().plusYears(21)));
        assertThrows(ApiException.class, () -> DateBounds.validateActionDueDate(LocalDate.of(1999, 1, 1)));
    }

    @Test
    void enforcesActivityPeriodBounds() {
        assertDoesNotThrow(() -> DateBounds.validateActivityPeriod(LocalDate.of(2020, 1, 1), LocalDate.of(2030, 12, 31)));
        assertThrows(ApiException.class, () -> DateBounds.validateActivityPeriod(LocalDate.of(1999, 12, 31), LocalDate.of(2026, 1, 1)));
        assertThrows(ApiException.class, () -> DateBounds.validateActivityPeriod(LocalDate.of(2026, 1, 1), LocalDate.now().plusYears(6)));
    }
}
