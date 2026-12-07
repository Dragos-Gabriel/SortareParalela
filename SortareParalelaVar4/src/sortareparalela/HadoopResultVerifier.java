
package sortareparalela;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public class HadoopResultVerifier {

    private HadoopResultVerifier() {
    }

    public static long verify(
            String outputFolder,
            long expectedCount) throws IOException {

        Path folder = Path.of(outputFolder);

        List<Path> files;

        try (Stream<Path> stream = Files.list(folder)) {

            files = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName()
                            .toString().startsWith("part-r-"))
                    .sorted()
                    .toList();
        }

        if (files.isEmpty()) {
            throw new IOException(
                    "Nu exista fisiere Hadoop part-r-*.");
        }

        long count = 0;
        Integer previous = null;

        for (Path file : files) {

            try (BufferedReader reader =
                    Files.newBufferedReader(file)) {

                String line;

                while ((line = reader.readLine()) != null) {

                    int current;

                    try {
                        current = Integer.parseInt(line.trim());
                    } catch (NumberFormatException e) {
                        throw new IOException(
                                "Output invalid in " + file, e);
                    }

                    if (previous != null
                            && previous > current) {

                        throw new IOException(
                                "Output-ul nu este sortat corect: "
                                + previous + " > " + current);
                    }

                    previous = current;
                    count++;
                }
            }
        }

        if (count != expectedCount) {
            throw new IOException(
                    "Numar incorect de elemente. Asteptat: "
                    + expectedCount + ", gasit: " + count);
        }

        System.out.println();
        System.out.println("Verificare Hadoop reusita.");
        System.out.println(
                "Elemente verificate: " + count);
        System.out.println(
                "Ordine: crescatoare.");

        return count;
    }
}

