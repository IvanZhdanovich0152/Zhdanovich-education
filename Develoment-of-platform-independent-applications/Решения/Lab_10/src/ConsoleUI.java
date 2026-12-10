import java.util.Scanner;

public class ConsoleUI {

    private final IrrigationService service;
    private final Scanner scanner;

    public ConsoleUI(IrrigationService service, Scanner scanner) {
        this.service = service;
        this.scanner = scanner;
    }

    public void start() {
        while (true) {
            printMenu();
            System.out.print("Выберите действие: ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    handleInitialization();
                    break;
                case "2":
                    handleInteractiveAppend();
                    break;
                case "3":
                    handleCalculateAndReport();
                    break;
                case "4":
                    handleViewReport();
                    break;
                case "0":
                    System.out.println("Завершение работы системы полива.");
                    return;
                default:
                    System.out.println("Неверный пункт меню. Повторите ввод.");
            }
            System.out.println();
        }
    }

    private void printMenu() {
        System.out.println("--- СИСТЕМА АВТОМАТИЧЕСКОГО ПОЛИВА В ТЕПЛИЦАХ ---");
        System.out.println("1. Первичная инициализация (Сброс системы и генерация файла данных)");
        System.out.println("2. Интерактивное добавление новой записи в файл");
        System.out.println("3. Указать файлы и выполнить расчет полива");
        System.out.println("4. Просмотр итогового отчета (Чтение с диска)");
        System.out.println("0. Выход");
    }

    private void handleInitialization() {
        printResult(service.initializeSystem());
    }

    private void handleInteractiveAppend() {
        if (!service.isInputFileReady()) {
            System.out.println("Ошибка: система не инициализирована или исходный файл еще не создан. Сначала выберите пункт 1.");
            return;
        }

        String valveId = promptValveId();
        int hours = promptIntInRange("Введите часы (0-23): ", 0, 23);
        int minutes = promptIntInRange("Введите минуты (0-59): ", 0, 59);
        String state = promptValveState();

        printResult(service.appendRecord(valveId, hours, minutes, state));
    }

    private void handleCalculateAndReport() {
        if (!service.isInitialized()) {
            System.out.println("Ошибка: система не инициализирована. Сначала выберите пункт 1.");
            return;
        }

        System.out.print("Путь к входному файлу (Enter для '" + IrrigationService.DEFAULT_INPUT_FILE + "'): ");
        String inputPath = scanner.nextLine().trim();

        System.out.print("Путь к выходному файлу (Enter для '" + IrrigationService.DEFAULT_OUTPUT_FILE + "'): ");
        String outputPath = scanner.nextLine().trim();

        printResult(service.processAndGenerateReport(inputPath, outputPath));
    }

    private void handleViewReport() {
        if (!service.isOutputFileReady()) {
            System.out.println("Ошибка: файл отчета '" + service.getCurrentOutputFile()
                    + "' не найден на диске. Сначала выполните пункт 3.");
            return;
        }

        OperationResult<IrrigationReport> result = service.readReportFromDisk();
        printResult(result);
        if (!result.isSuccess()) {
            return;
        }

        IrrigationReport report = result.value();
        System.out.println();
        System.out.printf("%-20s | %-12s | %s%n", "Сектор посадок", "Полив (мин)", "Статус клапанов");
        System.out.println("---------------------+--------------+----------------------------------------");
        for (ReportEntry entry : report.entries()) {
            System.out.printf("%-20s | %-12d | %s%n",
                    entry.sectorName(), entry.totalMinutes(), entry.status());
        }
        System.out.println();
        if (report.statsSummary() != null) {
            System.out.println(report.statsSummary());
        }
        System.out.println("Всего в отчете: " + report.entries().size()
                + " записей. Файл сохранен в кодировке UTF-8.");
    }

    private void printResult(OperationResult<?> result) {
        System.out.println((result.isSuccess() ? "[OK] " : "[ERR] ") + result.message());
    }

    private String promptValveId() {
        while (true) {
            System.out.print("Введите ID клапана (например, VLV-10): ");
            String rawId = scanner.nextLine().trim();
            if (rawId.contains(IrrigationService.DELIMITER)) {
                System.out.println("Ошибка: запрещено использовать разделитель '" + IrrigationService.DELIMITER + "'.");
                continue;
            }
            if (!service.isValidValveFormat(rawId)) {
                System.out.println("Ошибка: ID клапана должен соответствовать формату VLV-XX (где X — цифра).");
                continue;
            }
            if (!service.containsValve(rawId)) {
                System.out.println("Ошибка: клапан " + rawId.toUpperCase() + " не найден в справочнике.");
                continue;
            }
            return rawId.toUpperCase();
        }
    }

    private int promptIntInRange(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("Ошибка: значение должно быть от " + min + " до " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("Ошибка: введите корректное целое число.");
            }
        }
    }

    private String promptValveState() {
        while (true) {
            System.out.println("Выберите состояние клапана: 1. Подача воды включена (OPEN) | 2. Подача воды перекрыта (CLOSE)");
            System.out.print("Ваш выбор (1 или 2): ");
            String choice = scanner.nextLine().trim();
            if ("1".equals(choice)) {
                return "OPEN";
            }
            if ("2".equals(choice)) {
                return "CLOSE";
            }
            System.out.println("Ошибка: выберите 1 или 2.");
        }
    }
}