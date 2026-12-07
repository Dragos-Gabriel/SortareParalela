package sortareparalela;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class Main {

    private static final Scanner scanner =
            new Scanner(System.in);

    private static final BenchmarkService benchmarkService =
            new BenchmarkService();

    private static final List<BenchmarkResult> allResults =
            new ArrayList<>();

    public static void main(String[] args) {

        boolean running = true;

        System.out.println("======================================");
        System.out.println(" SORTARE JAVA + HADOOP MAPREDUCE");
        System.out.println("======================================");

        System.out.println(
                "Procesoare disponibile: "
                + Runtime.getRuntime().availableProcessors());

        while (running) {

            printMenu();

            int option = readInt("Alege optiunea: ");

            try {

                switch (option) {

                    case 1 -> testSingleFile();

                    case 2 -> testAllFiles();

                    case 3 -> {
                        ConsoleTable.print(allResults);
                        ConsoleTable.printAverageResults(allResults);
                    }

                    case 4 -> exportResults();

                    case 5 -> generateChart();

                    case 6 ->
                            ConsoleTable.printAverageResults(allResults);

                    case 7 ->
                            InputFileGenerator.generateAll();

                    case 8 -> analyzeMemory();

                    case 9 -> showJmxReport();

                    case 10 -> showProfilerInformation();

                    case 11 -> runHadoopLocal();

                    case 12 -> compareJavaAndHadoop();

                    case 0 -> {
                        running = false;
                        System.out.println("Aplicatia s-a inchis.");
                    }

                    default ->
                            System.out.println("Optiune invalida.");
                }

            } catch (IOException e) {

                System.err.println(
                        "Eroare: " + e.getMessage());

                e.printStackTrace();

            } catch (OutOfMemoryError e) {

                System.err.println(
                        "Memorie JVM insuficienta!");

                running = false;
            }
        }

        scanner.close();
    }

    private static void printMenu() {

        System.out.println();
        System.out.println("============= MENIU =============");

        System.out.println("1. Testeaza un fisier de input");
        System.out.println("2. Testeaza toate fisierele standard");
        System.out.println("3. Afiseaza rezultate si medii");
        System.out.println("4. Salveaza CSV si timpi medii");
        System.out.println("5. Genereaza grafic SVG");
        System.out.println("6. Afiseaza doar timpii medii");
        System.out.println("7. Genereaza fisiere de input");
        System.out.println("8. Analizeaza memoria estimata");
        System.out.println("9. Monitorizare memorie JMX");
        System.out.println("10. Informatii Memory Profiler");

        System.out.println("11. Sortare Hadoop MapReduce");
        System.out.println("12. Compara Java si Hadoop");

        System.out.println("0. Iesire");
        System.out.println("=================================");
    }

    private static void testSingleFile()
            throws IOException {

        String fileName = readInputFile();

        int tests = readTests();

        List<BenchmarkResult> results =
                benchmarkService.runBenchmark(
                        fileName, tests);

        allResults.addAll(results);

        ConsoleTable.print(results);
        ConsoleTable.printAverageResults(results);
    }

    private static void testAllFiles()
            throws IOException {

        int tests = readTests();

        List<BenchmarkResult> sessionResults =
                new ArrayList<>();

        for (int size : InputFileGenerator.SIZES) {

            String fileName =
                    "input/vector_" + size + ".txt";

            try {

                List<BenchmarkResult> results =
                        benchmarkService.runBenchmark(
                                fileName, tests);

                sessionResults.addAll(results);

            } catch (IOException e) {

                System.out.println(
                        "Fisier netestat: " + fileName);

                System.out.println(e.getMessage());
            }
        }

        allResults.clear();
        allResults.addAll(sessionResults);

        ConsoleTable.print(allResults);
        ConsoleTable.printAverageResults(allResults);
    }

    private static void exportResults()
            throws IOException {

        if (allResults.isEmpty()) {
            System.out.println("Nu exista rezultate.");
            return;
        }

        CsvExporter.export(
                allResults,
                "rezultate/rezultate.csv");

        CsvExporter.exportAverages(
                allResults,
                "rezultate/timpi_medii.csv");
    }

    private static void generateChart()
            throws IOException {

        if (allResults.isEmpty()) {
            System.out.println("Nu exista rezultate.");
            return;
        }

        ChartGenerator.generate(
                allResults, "rezultate/grafic.svg");
    }

    private static void analyzeMemory() {

        int size;

        do {
            size = readInt(
                    "Introdu numarul de elemente: ");
        } while (size <= 0);

        MemoryAnalyzer.analyze(size);
        MemoryAnalyzer.analyzeThreshold();
    }

    private static void showJmxReport()
            throws IOException {

        JmxMemoryMonitor.printReport();

        JmxMemoryMonitor.saveReport(
                "rezultate/memorie/raport_jmx.txt");
    }

    private static void showProfilerInformation() {

        System.out.println();
        System.out.println("======= MEMORY PROFILER =======");

        System.out.println(
                "Profilerul porneste la testele Java.");

        System.out.println(
                "Monitorizeaza heap, non-heap si GC.");

        System.out.println(
                "Rezultatele se salveaza in rezultate/memorie/.");
    }

    // ===========================================
    // NOU: SORTARE HADOOP MAPREDUCE
    // ===========================================

    private static HadoopSortJob.HadoopJobResult
            runHadoopLocal() throws IOException {

        String fileName = readInputFile();

        return executeHadoop(fileName);
    }

    private static HadoopSortJob.HadoopJobResult
            executeHadoop(String fileName) throws IOException {

        int expectedSize =
                InputFileReader.readSize(fileName);

        int reducers;

        do {
            reducers = readInt(
                    "Numar Reducer-e (1-8): ");
        } while (reducers < 1 || reducers > 8);

        // Fiecare executie primeste un folder nou.
        String outputFolder =
                "rezultate/hadoop/sortare_"
                + expectedSize + "_"
                + System.nanoTime();

        String inputUri =
                Path.of(fileName)
                    .toAbsolutePath()
                    .toUri()
                    .toString();

        String outputUri =
                Path.of(outputFolder)
                    .toAbsolutePath()
                    .toUri()
                    .toString();

        HadoopSortJob.HadoopJobResult result;

        try {

            result = HadoopSortJob.run(
                    inputUri,
                    outputUri,
                    reducers,
                    true);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IOException(
                    "Job Hadoop intrerupt.", e);

        } catch (ClassNotFoundException e) {

            throw new IOException(
                    "Clase Hadoop indisponibile.", e);
        }

        if (result.elementCount() != expectedSize) {

            throw new IOException(
                    "Hadoop a procesat "
                    + result.elementCount()
                    + " elemente, dar fisierul declara "
                    + expectedSize);
        }

        HadoopResultVerifier.verify(
                outputFolder,
                expectedSize);

        exportHadoopResult(result);

        return result;
    }

    // ===========================================
    // NOU: COMPARATIE JAVA SI HADOOP
    // ===========================================

    private static void compareJavaAndHadoop()
            throws IOException {

        String fileName = readInputFile();

        int tests = readTests();

        System.out.println();
        System.out.println("===== COMPARATIE JAVA =====");

        List<BenchmarkResult> results =
                benchmarkService.runBenchmark(
                        fileName, tests);

        allResults.addAll(results);

        ConsoleTable.print(results);
        ConsoleTable.printAverageResults(results);

        System.out.println();
        System.out.println("===== HADOOP MAPREDUCE =====");

        HadoopSortJob.HadoopJobResult hadoop =
                executeHadoop(fileName);

        System.out.println();
        System.out.println("===== REZUMAT =====");

        var averages =
                ConsoleTable.calculateAverages(results);

        int size = InputFileReader.readSize(fileName);

        var methods = averages.get(size);

        if (methods != null) {

            Double seq =
                    methods.get("Arrays.sort()");

            Double par =
                    methods.get("Arrays.parallelSort()");

            if (seq != null) {
                System.out.printf(
                        "Java secvential medie: %.3f ms%n",
                        seq);
            }

            if (par != null) {
                System.out.printf(
                        "Java paralel medie:    %.3f ms%n",
                        par);
            }
        }

        System.out.printf(
                "Hadoop job total:       %.3f ms%n",
                hadoop.getMilliseconds());

        System.out.println();
        System.out.println(
                "Atentie: timpul Hadoop include I/O, "
                + "Shuffle si pornirea jobului.");

        System.out.println(
                "Timpii Java masoara doar sortarea "
                + "vectorului din memorie.");
    }

    // ===========================================
    // EXPORT REZULTATE HADOOP
    // ===========================================

    private static void exportHadoopResult(
            HadoopSortJob.HadoopJobResult result)
            throws IOException {

        Path csv =
                Path.of("rezultate/hadoop_benchmark.csv");

        Files.createDirectories(csv.getParent());

        boolean newFile = !Files.exists(csv)
                || Files.size(csv) == 0;

        try (var writer = Files.newBufferedWriter(
                csv,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND)) {

            if (newFile) {
                writer.write(
                        "Input,Elemente,Reducere,"
                        + "Timp_ns,Timp_ms,Timp_secunde,"
                        + "Timp_minute,Output");
                writer.newLine();
            }

            writer.write(String.format(
                    Locale.US,
                    "%s,%d,%d,%d,%.3f,%.3f,%.6f,%s",
                    result.inputPath(),
                    result.elementCount(),
                    result.reducers(),
                    result.durationNs(),
                    result.getMilliseconds(),
                    result.getSeconds(),
                    result.getMinutes(),
                    result.outputPath()));

            writer.newLine();
        }

        System.out.println(
                "Rezultat Hadoop salvat in: "
                + csv.toAbsolutePath());
    }

    private static String readInputFile() {

        System.out.println();
        System.out.println(
                "Exemplu: input/vector_100000.txt");

        System.out.print("Calea fisierului: ");

        return scanner.nextLine().trim();
    }

    private static int readTests() {

        int tests;

        do {
            tests = readInt(
                    "Numar de teste (1-100): ");
        } while (tests < 1 || tests > 100);

        return tests;
    }

    private static int readInt(String message) {

        while (true) {

            System.out.print(message);

            String input = scanner.nextLine().trim();

            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println(
                        "Introdu un numar valid.");
            }
        }
    }
}
