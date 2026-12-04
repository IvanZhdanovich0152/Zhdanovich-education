import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.function.Consumer;

public class SwimmingPoolPackage {
    private static final String PORTION_DELIMITER = "||";
    private static final Pattern DATA_PATTERN = Pattern.compile(
            "[^:]*?(?<![A-Za-z0-9])(?<id>(?iu:br)-\\d{4})(?![A-Za-z0-9])[^:]*" +
                    ":[^:]*?(?<![0-9])(?<time>[0-9]{1,2}:[0-9]{2}|[0-9]{1,2}\\.[0-9]{2})(?![0-9])[^:]*" +
                    ":[^:]*?(?<![A-Za-z])(?<zone>POOL|SPA)(?![A-Za-z])[^:]*"
    );

    private static final String INPUT_STRING = """
            ## Br-1001++ : 08:15 : POOL ## ||
            ### BR-1002_ : 08.20 : SPA ||
            +BR-1003# : 08:25 : POOL ||
            br-1004++ : 08:30 : POOL ||
            BR-1001 : 09.00 : SPA ||
            ## BR-1005 : 09:15 : POOL + ||
            BR-1006_ : 09:30 : COOL ||
            BR-9999 : 09:45 : POOL ||
            БракЗаписи_# ||
            BR-1002 : 10:00 : POOL ||
            BR-1004 : 10:15 : SPA ||
            BR-1003 : 10:30 : POOL
            """;

    private Map<String, String> visitors = Map.of();
    private final List<Visit> catalog = new ArrayList<>();

    private TreeSet<String> uniqSurnamesPoolToday = new TreeSet<>();
    private int successCount;
    private int rejectedCount;
    private boolean initialized;

    public OperationResult initialize() {
        if (initialized) {
            return OperationResult.Fail("Система уже инициализирована.");
        }

        visitors = Map.of(
                "BR-1001", "Федоров И.С.",
                "BR-1002", "Егорова Т.В.",
                "BR-1003", "Иванов А.П.",
                "BR-1004", "Сидорова М.В.",
                "BR-1005", "Козлов Д.А.",
                "BR-1006", "Алексеева Н.И."
        );
        initialized = true;
        return OperationResult.Ok("Система готова к работе. База посетителей загружена.");
    }

    public OperationResult processStream() {
        if (!initialized) {
            return OperationResult.Fail("Система не инициализирована.");
        }

        String[] portions = INPUT_STRING.split(Pattern.quote(PORTION_DELIMITER));
        for (String portion : portions) {
            processPortion(portion);
        }

        return OperationResult.Ok(String.format(
                "Данные обработаны. Успешно: %d, отбраковано: %d.",
                successCount, rejectedCount
        ));
    }

    private void processPortion(String rawPortion) {
        Matcher matcher = DATA_PATTERN.matcher(rawPortion);
        if (!matcher.find()) {
            rejectedCount++;
            return;
        }

        String braceletId = matcher.group("id").toUpperCase();
        String visitorName = visitors.get(braceletId);
        if (visitorName == null) {
            rejectedCount++;
            return;
        }

        Visit.ZONE_TYPE zone = Visit.ZONE_TYPE.valueOf(matcher.group("zone"));


        if (zone == Visit.ZONE_TYPE.POOL) {
            uniqSurnamesPoolToday.add(visitorName.substring(0, visitorName.indexOf(' ')));
        }

        catalog.add(new Visit(braceletId, matcher.group("time"), zone));

        successCount++;
    }

    public List<String> getTodayPoolSurnames() {
        return List.copyOf(uniqSurnamesPoolToday);
    }
//10 10 11 18

    public void printReport(Consumer<String> out) {
        out.accept(" Отчет по посещениям \n");

        if (!initialized) {
            out.accept("Система не инициализирована.\n");
            return;
        }
        if (catalog.isEmpty()) {
            out.accept("История посещений пуста.\n");
        } else {
            int index = 1;
            for (Visit visit : catalog) {
                String line = index++ + ". "
                        + visitors.get(visit.visitId())
                        + " — " + visit.time()
                        + " — " + visit.zone();
                out.accept(line);
            }
        }

        List<String> surnames = getTodayPoolSurnames();
        out.accept("Уникальные фамилии в зоне POOL сегодня:\n");
        if (surnames.isEmpty()) {
            out.accept("Посещений нет.\n");
        } else {
            for (String surname : surnames) {
                out.accept(surname);
            }
        }
        out.accept("Успешных посещений: " + successCount);
        out.accept("Уникальных посетителей POOL: " + surnames.size());
        out.accept("Отбракованных записей: " + rejectedCount + "\n");
    }

    public int getSuccessCount() {
        return successCount;
    }

    public int getRejectedCount() {
        return rejectedCount;
    }

}
