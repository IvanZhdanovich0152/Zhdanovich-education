import java.util.Scanner;
public class ui {
    private final LibraryCatalogPackage manager = new LibraryCatalogPackage();
    private final Scanner scanner = new Scanner(System.in);

    public void run() {
        printHeader();

        while (true) {
            System.out.println("Выберите действие:");
            System.out.println("  1 — Прочитать пакет данных");
            System.out.println("  2 — Показать отчёт");
            System.out.println("  3 — Выход");
            System.out.print("> ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> handleInput();
                case "2" -> System.out.println(manager.buildReport());
                case "3" -> {
                    System.out.println("Завершение работы.");
                    return;
                }
                default -> System.out.println("Неизвестная команда. Повторите ввод.");
            }
        }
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
        System.out.println("========================================");
        System.out.println("  КАТАЛОГ БИБЛИОТЕЧНОГО ФОНДА ");
        System.out.println("========================================");
    }
}