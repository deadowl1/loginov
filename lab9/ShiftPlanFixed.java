// 5.1 Ваш исправленный вариант
import java.io.FileWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

public class ShiftPlanFixed {

    private static final double MAX_HOURS_PER_SHIFT = 10.0;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public static void main(String[] args) {
        runSelfChecks();
    }

    public static String buildShiftPlan(List<Brigade> brigades, int need) {
        if (brigades == null) {
            throw new IllegalArgumentException("Список бригад не может быть null");
        }
        if (need < 0) {
            throw new IllegalArgumentException("Требуемое количество бригад не может быть отрицательным: " + need);
        }

        List<Brigade> eligible = new ArrayList<>();
        for (Brigade brigade : brigades) {
            if (brigade == null) {
                throw new IllegalArgumentException("Элемент списка бригад не может быть null");
            }
            if (brigade.getHoursPerShift() <= MAX_HOURS_PER_SHIFT && brigade.isAdmitted()) {
                eligible.add(brigade);
            }
        }

        if (eligible.size() < need) {
            throw new IllegalArgumentException(
                    "Недостаточно допущенных бригад: требуется " + need + ", доступно " + eligible.size());
        }

        StringJoiner joiner = new StringJoiner("");
        for (int i = 0; i < need; i++) {
            joiner.add(eligible.get(i).getLastName()).add("; ");
        }
        return joiner.toString();
    }

    public static String make(List<Brigade> brigades, int need, Path outputFile, List<String> log) {
        if (outputFile == null || log == null) {
            throw new IllegalArgumentException("Путь к файлу и журнал не могут быть null");
        }
        String result = buildShiftPlan(brigades, need);

        try (FileWriter writer = new FileWriter(outputFile.toFile(), StandardCharsets.UTF_8)) {
            writer.write(result);
        } catch (IOException e) {
            throw new UncheckedIOException("Ошибка записи наряда в файл: " + outputFile, e);
        }

        log.add(LocalDate.now().format(DATE_FORMATTER) + " наряд сформирован");
        return result;
    }

    private static void runSelfChecks() {
        List<Brigade> sample = List.of(
                new Brigade("Иванов", 11.0, true),
                new Brigade("Петров", 0.0, true),
                new Brigade("Сидоров", 4.5, false),
                new Brigade("Козлов", 8.0, true)
        );

        // 1. Характеризующий тест: сохранение поведения на корректных данных без мутации списка
        String plan = buildShiftPlan(sample, 2);
        check("Характеризующий тест (2 бригады)", "Петров; Козлов; ".equals(plan) && sample.size() == 4);

        // 2. Граничное значение часов (ровно 10.0 часов допускается)
        List<Brigade> boundaryList = List.of(new Brigade("Смирнов", 10.0, true));
        check("Граничное значение 10.0 часов", "Смирнов; ".equals(buildShiftPlan(boundaryList, 1)));

        // 3. Проверка записи в файл и обновления журнала
        try {
            Path tempFile = Files.createTempFile("shift_plan_test", ".txt");
            List<String> testLog = new ArrayList<>();
            String fileResult = make(sample, 2, tempFile, testLog);
            String fileContent = Files.readString(tempFile, StandardCharsets.UTF_8);
            Files.deleteIfExists(tempFile);
            check("Запись в файл и логирование",
                    "Петров; Козлов; ".equals(fileResult)
                            && "Петров; Козлов; ".equals(fileContent)
                            && testLog.size() == 1);
        } catch (IOException e) {
            check("Запись в файл и логирование", false);
        }

        // 4. Исключение при нехватке доступных бригад (need = 3 при 2 доступных)
        boolean threwOnNotEnough = false;
        try {
            buildShiftPlan(sample, 3);
        } catch (IllegalArgumentException e) {
            threwOnNotEnough = true;
        }
        check("Исключение при нехватке бригад", threwOnNotEnough);

        // 5. Исключение при некорректных входных данных (отрицательное need и отрицательные часы)
        boolean threwOnInvalidInput = false;
        try {
            buildShiftPlan(sample, -1);
        } catch (IllegalArgumentException e) {
            try {
                new Brigade("Тест", -2.0, true);
            } catch (IllegalArgumentException e2) {
                threwOnInvalidInput = true;
            }
        }
        check("Исключение при некорректных аргументах", threwOnInvalidInput);

        // 6. Исключение при ошибке записи в недоступный файл (не проглатывается)
        boolean threwOnIoError = false;
        try {
            make(sample, 1, Path.of(""), new ArrayList<>());
        } catch (UncheckedIOException e) {
            threwOnIoError = true;
        }
        check("Проброс ошибки ввода-вывода при сбое записи", threwOnIoError);
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            System.out.println("[OK] " + name);
        } else {
            System.out.println("[FAIL] " + name);
            throw new AssertionError("Провалена проверка: " + name);
        }
    }
}

class Brigade {
    private final String lastName;
    private final double hoursPerShift;
    private final boolean admitted;

    Brigade(String lastName, double hoursPerShift, boolean admitted) {
        if (lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("Фамилия бригадира не может быть пустой");
        }
        if (hoursPerShift < 0 || Double.isNaN(hoursPerShift)) {
            throw new IllegalArgumentException("Часы за смену не могут быть отрицательными");
        }
        this.lastName = lastName;
        this.hoursPerShift = hoursPerShift;
        this.admitted = admitted;
    }

    public String getLastName() {
        return lastName;
    }

    public double getHoursPerShift() {
        return hoursPerShift;
    }

    public boolean isAdmitted() {
        return admitted;
    }
}
