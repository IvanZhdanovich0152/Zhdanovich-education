import java.util.Scanner;
public class ui {
    private final SwimmingPoolPackage manager = new SwimmingPoolPackage();
    private final Scanner scanner = new Scanner(System.in);

    public void run() {
        printHeader();

        while (true) {
            System.out.println("Выберите действие:");
            System.out.println("  1 — Инициализировать систему");
            System.out.println("  2 — Обработать пакет данных");
            System.out.println("  3 — Сформировать отчёт");
            System.out.println("  0 — Выход");
            System.out.print("> ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> handleInitialization();
                case "2" -> handleInput();
                case "3" -> manager.printReport(System.out::println);
                case "0" -> {
                    System.out.println("Завершение работы.");
                    return;
                }
                default -> System.out.println("Неизвестная команда. Повторите ввод.");
            }
        }
    }

    private void handleInitialization() {
        OperationResult result = manager.initialize();
        System.out.println((result.isSuccess() ? "[OK] " : "[ERR] ") + result.message());
    }

    private void handleInput() {
        OperationResult result = manager.processStream();
        System.out.println((result.isSuccess() ? "[OK] " : "[ERR] ") + result.message());

        if (result.isSuccess()) {
            System.out.printf("Текущая статистика — успешно: %d, отбраковано: %d%n",
                    manager.getSuccessCount(), manager.getRejectedCount());
        }
    }

    private void printHeader() {
        System.out.println("  УЧЕТ ПОСЕЩЕНИЙ СПОРТКОМПЛЕКСА ");
    }
}
