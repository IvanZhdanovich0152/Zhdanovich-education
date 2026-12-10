// Вариант 10
import java.util.Scanner;
void main() {
    IrrigationService service = new IrrigationService();
    Scanner scanner = new Scanner(System.in);
    ConsoleUI ui = new ConsoleUI(service, scanner);
    ui.start();
}