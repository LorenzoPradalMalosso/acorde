package br.com.acorde.platform.validation;

import br.com.acorde.platform.errors.ApiException;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;

/** Shared date bounds for operational activities, goals, and reduction actions. */
public final class DateBounds {
    public static final LocalDate MIN_DATE = LocalDate.of(2000, 1, 1);
    public static final int MAX_PLANNING_YEARS = 20;
    public static final int MAX_ACTIVITY_YEARS = 5;

    private DateBounds() {}

    public static LocalDate maxPlanningDate() {
        return LocalDate.now().plusYears(MAX_PLANNING_YEARS);
    }

    public static LocalDate maxActivityDate() {
        return LocalDate.now().plusYears(MAX_ACTIVITY_YEARS);
    }

    public static void validateActivityPeriod(LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw badRequest("Período final deve ser igual ou posterior ao inicial.");
        }
        LocalDate max = maxActivityDate();
        if (start.isBefore(MIN_DATE) || end.isAfter(max)) {
            throw badRequest("O período da atividade deve estar entre " + MIN_DATE + " e " + max + ".");
        }
    }

    public static void validateGoalDates(LocalDate baseStart, LocalDate baseEnd, LocalDate dueDate) {
        if (baseEnd.isBefore(baseStart)) {
            throw badRequest("O fim do período-base deve ser igual ou posterior ao início.");
        }
        LocalDate max = maxPlanningDate();
        if (baseStart.isBefore(MIN_DATE) || baseEnd.isAfter(max)) {
            throw badRequest("O período-base da meta deve estar entre " + MIN_DATE + " e " + max + ".");
        }
        if (dueDate.isBefore(MIN_DATE) || dueDate.isAfter(max)) {
            throw badRequest("O prazo da meta deve estar entre " + MIN_DATE + " e " + max + ".");
        }
        if (dueDate.isBefore(baseEnd)) {
            throw badRequest("O prazo da meta deve ser igual ou posterior ao fim do período-base.");
        }
    }

    public static void validateActionDueDate(LocalDate dueDate) {
        LocalDate max = maxPlanningDate();
        if (dueDate.isBefore(MIN_DATE) || dueDate.isAfter(max)) {
            throw badRequest("O prazo da ação deve estar entre " + MIN_DATE + " e " + max + ".");
        }
    }

    private static ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "validation_error", message);
    }
}
