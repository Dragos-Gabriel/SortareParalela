
package sortareparalela;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class BenchmarkService {

    public List<BenchmarkResult> runBenchmark(
            String fileName,
            int numberOfTests) throws IOException {

        if (numberOfTests <= 0) {
            throw new IllegalArgumentException(
                    "Numarul de teste trebuie sa fie pozitiv.");
        }

        int size = InputFileReader.readSize(fileName);

        MemoryAnalyzer.analyze(size);

        if (!MemoryAnalyzer.canRun(size)) {
            throw new IOException(
                    "Test oprit preventiv: estimarea de "
                    + "memorie depaseste pragul permis.");
        }

        List<BenchmarkResult> results = new ArrayList<>();

        String inputName = Path.of(fileName)
                .getFileName()
                .toString()
                .replaceAll("[^a-zA-Z0-9_-]", "_");

        String profileFile =
                "rezultate/memorie/profil_"
                + inputName + "_"
                + System.nanoTime() + ".csv";

        // Profilerul functioneaza in timpul benchmark-ului.
        try (MemoryProfiler profiler =
                new MemoryProfiler(profileFile)) {

            profiler.markPhase("Citire_fisier");

            int[] original =
                    InputFileReader.readVector(fileName);

            System.out.println();
            System.out.println("========== BENCHMARK ==========");
            System.out.println("Fisier: " + fileName);
            System.out.println("Elemente: " + size);
            System.out.println("Teste: " + numberOfTests);

            for (int test = 1; test <= numberOfTests; test++) {

                System.out.println();
                System.out.println(
                        "Testul " + test + "/" + numberOfTests);

                profiler.markPhase("Creare_copii_test_" + test);

                int[] sequentialArray =
                        Arrays.copyOf(
                                original, original.length);

                int[] parallelArray =
                        Arrays.copyOf(
                                original, original.length);

                long sequentialTime;
                long parallelTime;

                // Alternam ordinea sortarilor.
                if (test % 2 == 1) {

                    profiler.markPhase(
                            "Sortare_secventiala_test_" + test);

                    long start = System.nanoTime();

                    SortingService.sequentialSort(
                            sequentialArray);

                    sequentialTime =
                            System.nanoTime() - start;

                    profiler.markPhase(
                            "Sortare_paralela_test_" + test);

                    start = System.nanoTime();

                    SortingService.parallelSort(
                            parallelArray);

                    parallelTime =
                            System.nanoTime() - start;

                } else {

                    profiler.markPhase(
                            "Sortare_paralela_test_" + test);

                    long start = System.nanoTime();

                    SortingService.parallelSort(
                            parallelArray);

                    parallelTime =
                            System.nanoTime() - start;

                    profiler.markPhase(
                            "Sortare_secventiala_test_" + test);

                    start = System.nanoTime();

                    SortingService.sequentialSort(
                            sequentialArray);

                    sequentialTime =
                            System.nanoTime() - start;
                }

                profiler.markPhase(
                        "Verificare_test_" + test);

                if (!isSorted(sequentialArray)) {
                    throw new IllegalStateException(
                            "Sortarea secventiala este incorecta.");
                }

                if (!isSorted(parallelArray)) {
                    throw new IllegalStateException(
                            "Sortarea paralela este incorecta.");
                }

                if (!Arrays.equals(
                        sequentialArray, parallelArray)) {

                    throw new IllegalStateException(
                            "Rezultatele sortarilor sunt diferite.");
                }

                BenchmarkResult seqResult =
                        new BenchmarkResult(
                                fileName,
                                size,
                                test,
                                "Arrays.sort()",
                                sequentialTime);

                BenchmarkResult parResult =
                        new BenchmarkResult(
                                fileName,
                                size,
                                test,
                                "Arrays.parallelSort()",
                                parallelTime);

                results.add(seqResult);
                results.add(parResult);

                System.out.printf(
                        "Secvential: %.3f ms%n",
                        seqResult.getTimeMilliseconds());

                System.out.printf(
                        "Paralel:    %.3f ms%n",
                        parResult.getTimeMilliseconds());

                System.out.println(
                        "Verificare: rezultate corecte si identice.");
            }

            profiler.markPhase("Finalizare");
        }

        return results;
    }

    private boolean isSorted(int[] array) {

        for (int i = 1; i < array.length; i++) {

            if (array[i - 1] > array[i]) {
                return false;
            }
        }

        return true;
    }
}

