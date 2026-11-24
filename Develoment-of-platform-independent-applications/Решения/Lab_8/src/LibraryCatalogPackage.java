import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.List;
import java.util.ArrayList;


public class LibraryCatalogPackage {
    private static final String PORTION_DELIMITER = "//";
    private static final Pattern DATA_PATTERN = Pattern.compile(
            "(?<id>(?iu:кн)-\\d{3}-\\d{2})[^;]*" +
                    ";[^;]*?(?<![а-яА-ЯёЁa-zA-Z])(?iu:год)(?![а-яА-ЯёЁa-zA-Z])[^\\d;]*(?<year>\\d{4})\\b[^;]*" +
                    ";[^а-яА-ЯёЁa-zA-Z]*(?<author>[а-яА-ЯёЁa-zA-Z]+(?:[^а-яА-ЯёЁa-zA-Z;]+[а-яА-ЯёЁa-zA-Z]+)*)"
    );

    private final List<Book> catalog = new ArrayList<>();
    private int successCount = 0;
    private int rejectedCount = 0;

    String rawStream = """ 
                Кн-123-45 ; ГОд:#*#!&^# 1995 Г. ; # александр^#^@&сергеевич пушкин_ //
                ###КН-572-00++ ; по гОд а: 2020 ; лев толстой//
                КРИВАЯ_СТРОКА_БРАК //
                #*#^@%КН-77@7-88 ; год: 2015 Г. ; антон чехов++ //
                КН-235-13 ; 6вао гОД: 1995 Г. ; Анджей саПковСкий
                """;

    public OperationResult processStream() {
        if (rawStream == null || rawStream.isBlank()) {
            return OperationResult.Fail("Input stream blank or null.");
        }
        String[] portions = rawStream.split(PORTION_DELIMITER);

        for (String portion : portions) {
            processPortion(portion);
        }
        return OperationResult.Ok(
                String.format("Process done. Success : %d, Rejected: %d",
                        successCount, rejectedCount));
    }

    private void processPortion(String rawPortion) {
        Matcher matcher = DATA_PATTERN.matcher(rawPortion);
        if (matcher.find()) {
            String id = matcher.group("id").toUpperCase();
            String year = matcher.group("year");

            String[] rawAuthor = matcher.group("author").split("[^а-яА-ЯёЁa-zA-Z]+");
            StringBuilder sb = new StringBuilder();

            for (String s : rawAuthor) {
                sb.append(capitalizeWord(s)).append(" ");
            }

            String author = sb.toString();


            catalog.add(new Book(id, year, author));
            successCount++;
        } else {
            rejectedCount++;
        }
    }

    private static String capitalizeWord(String word) {
        if (word == null || word.isEmpty()) return "";
        return word.substring(0, 1).toUpperCase() + word.substring(1).toLowerCase();
    }


    public String buildReport() {
        StringBuilder sb = new StringBuilder();

        sb.append("******************* Library Catalog *******************\n");

        if (catalog.isEmpty()) {
            sb.append("Catalog empty: no success record.\n");
        } else {
            int index = 1;
            for (Book book : catalog) {
                sb.append(index++).append(". [")
                        .append(book.bookId()).append("] ")
                        .append(book.AuthorAndTitle())
                        .append(" — ").append(book.year()).append(" г.\n");
            }
        }

        sb.append("-------------------------------------------------------\n");
        sb.append("Success: ").append(successCount)
                .append(", Rejected: ").append(rejectedCount).append('\n');
        sb.append("*******************************************************\n");

        return sb.toString();
    }

    public int getSuccessCount() {
        return successCount;
    }

    public int getRejectedCount() {
        return rejectedCount;
    }

}

