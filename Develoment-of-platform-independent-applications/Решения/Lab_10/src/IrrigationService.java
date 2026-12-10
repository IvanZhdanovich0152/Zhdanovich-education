import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class IrrigationService {

    public static final Charset WINDOWS_1251 = Charset.forName("Windows-1251");
    public static final Charset UTF_8 = StandardCharsets.UTF_8;
    public static final String DEFAULT_INPUT_FILE = "valve_logs.txt";
    public static final String DEFAULT_OUTPUT_FILE = "water_report.txt";
    public static final String DELIMITER = "->";

    private static final Pattern RECORD_PATTERN = Pattern.compile(
            "^(?:(?!->).)*?V[+<>\\s]*L[+<>\\s]*V[+<>\\s]*-[+<>\\s]*([0-9])[+<>\\s]*([0-9])"
                    + "(?:(?!->).)*->[+<>\\s]*((?:[01]?[0-9]|2[0-3]))[+<>\\s]*:[+<>\\s]*([0-5][0-9])"
                    + "[+<>\\s]*->[+<>\\s]*(O[+<>\\s]*P[+<>\\s]*E[+<>\\s]*N|C[+<>\\s]*L[+<>\\s]*O[+<>\\s]*S[+<>\\s]*E)"
                    + "[+<>\\s]*$",
            Pattern.CASE_INSENSITIVE);

    private final Map<String, String> valveDirectory = new HashMap<>();
    private boolean initialized = false;
    private String currentInputFile = DEFAULT_INPUT_FILE;
    private String currentOutputFile = DEFAULT_OUTPUT_FILE;

    public boolean isInitialized() {
        return initialized;
    }

    public boolean isInputFileReady() {
        return initialized && new File(currentInputFile).exists();
    }

    public boolean isOutputFileReady() {
        return new File(currentOutputFile).exists();
    }

    public String getCurrentInputFile() {
        return currentInputFile;
    }

    public String getCurrentOutputFile() {
        return currentOutputFile;
    }

    public boolean isValidValveFormat(String rawId) {
        if (rawId == null) {
            return false;
        }
        String valveId = rawId.trim();
        return valveId.length() == 6
                && valveId.regionMatches(true, 0, "VLV-", 0, 4)
                && valveId.charAt(4) >= '0' && valveId.charAt(4) <= '9'
                && valveId.charAt(5) >= '0' && valveId.charAt(5) <= '9';
    }

    public boolean containsValve(String valveId) {
        return valveId != null && valveDirectory.containsKey(valveId.trim().toUpperCase());
    }

    public Map<String, String> getValveDirectory() {
        return Collections.unmodifiableMap(valveDirectory);
    }

    public OperationResult<Void> initializeSystem() {
        initialized = false;
        valveDirectory.clear();
        valveDirectory.put("VLV-10", "Сектор Клубника");
        valveDirectory.put("VLV-20", "Сектор Перец");
        valveDirectory.put("VLV-30", "Сектор Томаты");
        valveDirectory.put("VLV-40", "Сектор Огурцы");
        valveDirectory.put("VLV-50", "Сектор Зелень");

        String[] sampleLogs = {
                "VLV-10 -> 06:00 -> OPEN",
                "+<VLV-20> -> 06:15 -> OPEN",
                "БРАК_СБОЙ_ДАТЧИКА_ВЛАЖНОСТИ",
                "vlv-10 -> 07:30 -> close",
                "VLV-20 -> 06:45 -> OPEN",
                "VLV-20 -> 08:00 -> CLOSE",
                "VLV-30 -> 09:00 -> CLOSE",
                "VLV-40 -> 10:00 -> OPEN",
                "VLV-40 -> 11:20 -> CLOSE",
                "VLV-50 -> 12:00 -> OPEN",
                "<VLV-99>+ -> 12:10 -> OPEN",
                "VLV-10 -> 14:00 -> OPEN",
                "VLV-10 -> 14:45 -> CLOSE"
        };

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(DEFAULT_INPUT_FILE, false), WINDOWS_1251))) {
            for (String line : sampleLogs) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            return OperationResult.fail("Ошибка при создании файла данных: " + e.getMessage());
        }

        currentInputFile = DEFAULT_INPUT_FILE;
        currentOutputFile = DEFAULT_OUTPUT_FILE;
        initialized = true;
        return OperationResult.ok("Система инициализирована. Эталонный файл данных создан в кодировке Windows-1251.");
    }

    public OperationResult<Void> appendRecord(String valveId, int hours, int minutes, String state) {
        if (!isInputFileReady()) {
            return OperationResult.fail("Система не инициализирована или входной файл отсутствует.");
        }
        if (valveId == null) {
            return OperationResult.fail("ID клапана не может быть пустым.");
        }
        String normalizedId = valveId.trim().toUpperCase();
        if (!containsValve(normalizedId)) {
            return OperationResult.fail("Клапан не найден в справочнике: " + normalizedId);
        }
        if (hours < 0 || hours > 23 || minutes < 0 || minutes > 59) {
            return OperationResult.fail("Некорректное время.");
        }
        if (!"OPEN".equals(state) && !"CLOSE".equals(state)) {
            return OperationResult.fail("Состояние должно быть OPEN или CLOSE.");
        }

        String record = String.format("%s -> %02d:%02d -> %s", normalizedId, hours, minutes, state);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(currentInputFile, true), WINDOWS_1251))) {
            writer.write(record);
            writer.newLine();
        } catch (IOException e) {
            return OperationResult.fail("Ошибка при дозаписи в файл: " + e.getMessage());
        }
        return OperationResult.ok("Новая запись успешно добавлена в конец файла.");
    }

    public OperationResult<Void> processAndGenerateReport(String inputPath, String outputPath) {
        if (!initialized) {
            return OperationResult.fail("Система не инициализирована.");
        }

        String resolvedInput = (inputPath == null || inputPath.trim().isEmpty()) ? DEFAULT_INPUT_FILE : inputPath.trim();
        String resolvedOutput = (outputPath == null || outputPath.trim().isEmpty()) ? DEFAULT_OUTPUT_FILE : outputPath.trim();

        File inFile = new File(resolvedInput);
        if (!inFile.exists()) {
            return OperationResult.fail("Входной файл не найден: " + resolvedInput);
        }

        Map<String, ValveStats> statsMap = new HashMap<>();
        for (Map.Entry<String, String> entry : valveDirectory.entrySet()) {
            statsMap.put(entry.getKey(), new ValveStats(entry.getKey(), entry.getValue()));
        }

        int processedCount = 0;
        int rejectedCount = 0;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(inFile), WINDOWS_1251))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                if (processLine(line, statsMap)) {
                    processedCount++;
                } else {
                    rejectedCount++;
                }
            }

            for (ValveStats stats : statsMap.values()) {
                if (stats.isOpen()) {
                    stats.setViolation(true);
                    stats.setFloodRisk(true);
                }
            }

            List<ValveStats> sortedStats = new ArrayList<>(statsMap.values());
            sortedStats.sort(Comparator.comparing(ValveStats::getSectorName));

            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(resolvedOutput, false), UTF_8))) {
                writer.write("ОТЧЕТ О РАБОТЕ СИСТЕМЫ ПОЛИВА В ТЕПЛИЦАХ");
                writer.newLine();
                for (ValveStats stats : sortedStats) {
                    writer.write(String.format("%s | %d | %s",
                            stats.getSectorName(),
                            stats.getTotalMinutes(),
                            formatStatus(stats)));
                    writer.newLine();
                }
                writer.write(String.format(
                        "СТАТИСТИКА: Успешно обработано строк: %d | Записей в отчете: %d | Отбраковано (брак): %d",
                        processedCount, sortedStats.size(), rejectedCount));
                writer.newLine();
            }
        } catch (IOException e) {
            return OperationResult.fail("Ошибка при чтении входного файла или записи отчета: " + e.getMessage());
        }

        currentInputFile = resolvedInput;
        currentOutputFile = resolvedOutput;
        return OperationResult.ok("Расчет выполнен успешно. Итоговый отчет сохранен в '"
                + currentOutputFile + "' (UTF-8).");
    }

    /**
     * Пункт 4: Верификация сохранения — чтение готового отчёта строго с диска в UTF-8.
     */
    public OperationResult<IrrigationReport> readReportFromDisk() {
        File reportFile = new File(currentOutputFile);
        if (!reportFile.exists()) {
            return OperationResult.fail("Файл отчета не найден на диске: " + currentOutputFile);
        }

        List<ReportEntry> entries = new ArrayList<>();
        String statsSummary = null;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(reportFile), UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("ОТЧЕТ") || line.trim().isEmpty()) {
                    continue;
                }
                if (line.startsWith("СТАТИСТИКА:")) {
                    statsSummary = line;
                    continue;
                }
                String[] cols = line.split("\\|");
                if (cols.length == 3) {
                    String sector = cols[0].trim();
                    int minutes = Integer.parseInt(cols[1].trim());
                    String status = cols[2].trim();
                    entries.add(new ReportEntry(sector, minutes, status));
                }
            }
        } catch (IOException e) {
            return OperationResult.fail("Ошибка при чтении файла отчета: " + e.getMessage());
        } catch (NumberFormatException e) {
            return OperationResult.fail("Некорректный формат данных в файле отчета: " + e.getMessage());
        }
        return OperationResult.ok(new IrrigationReport(entries, statsSummary), "Отчет успешно прочитан.");
    }

    private boolean processLine(String rawLine, Map<String, ValveStats> statsMap) {
        Matcher matcher = RECORD_PATTERN.matcher(rawLine);
        if (!matcher.matches()) {
            return false;
        }

        String valveId = "VLV-" + matcher.group(1) + matcher.group(2);
        ValveStats stats = statsMap.get(valveId);
        if (stats == null) {
            return false;
        }

        int hours = Integer.parseInt(matcher.group(3));
        int minutes = Integer.parseInt(matcher.group(4));
        int eventMinutes = hours * 60 + minutes;

        if (Character.toUpperCase(matcher.group(5).charAt(0)) == 'O') {
            if (stats.isOpen()) {
                stats.setViolation(true);
            }
            stats.setOpen(true);
            stats.setOpenMinutes(eventMinutes);
            return true;
        }
        if (!stats.isOpen()) {
            stats.setViolation(true);
            stats.setFloodRisk(true);
        } else {
            if (eventMinutes >= stats.getOpenMinutes()) {
                stats.addMinutes(eventMinutes - stats.getOpenMinutes());
            } else {
                stats.setViolation(true);
            }
            stats.setOpen(false);
        }
        return true;
    }

    private String formatStatus(ValveStats stats) {
        if (!stats.hasViolation()) {
            return "✅ Полив штатный";
        }
        if (stats.hasFloodRisk()) {
            return "⚠️ Сбой клапанов (🌊 РИСК ЗАТОПЛЕНИЯ)";
        }
        return "⚠️ Сбой клапанов";
    }
}