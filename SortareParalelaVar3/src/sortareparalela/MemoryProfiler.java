
package sortareparalela;

import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class MemoryProfiler implements AutoCloseable {

    private static final long INTERVAL_MS = 50;

    private record Sample(
            long elapsedMs,
            String phase,
            long heapUsed,
            long heapCommitted,
            long heapMax,
            long nonHeapUsed,
            long gcCount,
            long gcTimeMs) {
    }

    private final String fileName;
    private final long startNs;
    private final long initialGcCount;
    private final long initialGcTime;

    private final MemoryMXBean memoryBean;
    private final List<Sample> samples;
    private final ScheduledExecutorService scheduler;

    private volatile String currentPhase = "Initializare";
    private boolean closed = false;

    public MemoryProfiler(String fileName) {

        this.fileName = fileName;
        this.startNs = System.nanoTime();

        this.memoryBean =
                ManagementFactory.getMemoryMXBean();

        this.initialGcCount =
                JmxMemoryMonitor.getGcCount();

        this.initialGcTime =
                JmxMemoryMonitor.getGcTime();

        this.samples = new ArrayList<>();

        this.scheduler =
                Executors.newSingleThreadScheduledExecutor(r -> {

                    Thread thread =
                            new Thread(r, "MemoryProfiler");

                    thread.setDaemon(true);
                    return thread;
                });

        // Prima masuratoare
        capture();

        // Masurare periodica la fiecare 50 ms
        scheduler.scheduleAtFixedRate(
                this::capture,
                INTERVAL_MS,
                INTERVAL_MS,
                TimeUnit.MILLISECONDS);
    }

    public void markPhase(String phase) {
        currentPhase = phase;
        capture();
    }

    private synchronized void capture() {

        if (closed) {
            return;
        }

        try {

            MemoryUsage heap =
                    memoryBean.getHeapMemoryUsage();

            MemoryUsage nonHeap =
                    memoryBean.getNonHeapMemoryUsage();

            long elapsed =
                    (System.nanoTime() - startNs) / 1_000_000;

            samples.add(new Sample(
                    elapsed,
                    currentPhase,
                    heap.getUsed(),
                    heap.getCommitted(),
                    heap.getMax(),
                    nonHeap.getUsed(),
                    JmxMemoryMonitor.getGcCount(),
                    JmxMemoryMonitor.getGcTime()));

        } catch (RuntimeException e) {
            System.err.println(
                    "Eroare la esantionarea memoriei: "
                    + e.getMessage());
        }
    }

    private synchronized List<Sample> snapshot() {
        return new ArrayList<>(samples);
    }

    private void exportCsv() throws IOException {

        Path path = Path.of(fileName);

        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }

        List<Sample> data = snapshot();

        try (BufferedWriter writer =
                Files.newBufferedWriter(path)) {

            writer.write(
                    "Timp_ms,Faza,Heap_utilizat_MiB,"
                    + "Heap_alocat_MiB,Heap_maxim_MiB,"
                    + "NonHeap_utilizat_MiB,"
                    + "GC_numar_total,GC_timp_total_ms");

            writer.newLine();

            for (Sample s : data) {

                writer.write(String.format(
                        Locale.US,
                        "%d,%s,%.3f,%.3f,%.3f,%.3f,%d,%d",
                        s.elapsedMs(),
                        s.phase(),
                        JmxMemoryMonitor.toMiB(s.heapUsed()),
                        JmxMemoryMonitor.toMiB(s.heapCommitted()),
                        JmxMemoryMonitor.toMiB(s.heapMax()),
                        JmxMemoryMonitor.toMiB(s.nonHeapUsed()),
                        s.gcCount(),
                        s.gcTimeMs()));

                writer.newLine();
            }
        }

        System.out.println(
                "Profil memorie salvat: "
                + path.toAbsolutePath());
    }

    public void printSummary() {

        List<Sample> data = snapshot();

        if (data.isEmpty()) {
            return;
        }

        long maxHeapUsed = 0;
        long maxNonHeapUsed = 0;

        for (Sample s : data) {

            maxHeapUsed =
                    Math.max(maxHeapUsed, s.heapUsed());

            maxNonHeapUsed =
                    Math.max(maxNonHeapUsed, s.nonHeapUsed());
        }

        long gcCountDelta =
                JmxMemoryMonitor.getGcCount()
                - initialGcCount;

        long gcTimeDelta =
                JmxMemoryMonitor.getGcTime()
                - initialGcTime;

        System.out.println();
        System.out.println(
                "========== MEMORY PROFILER ==========");

        System.out.printf(
                Locale.US,
                "Varf heap observat: %.2f MiB%n",
                JmxMemoryMonitor.toMiB(maxHeapUsed));

        System.out.printf(
                Locale.US,
                "Varf non-heap observat: %.2f MiB%n",
                JmxMemoryMonitor.toMiB(maxNonHeapUsed));

        System.out.println(
                "Esantioane colectate: " + data.size());

        System.out.println(
                "Colectari GC in interval: "
                + gcCountDelta);

        System.out.println(
                "Timp GC suplimentar: "
                + gcTimeDelta + " ms");

        System.out.println(
                "Nota: varful este maximul esantionat, "
                + "nu neaparat varful absolut.");

        System.out.println(
                "=====================================");
    }

    @Override
    public void close() throws IOException {

        scheduler.shutdown();

        try {
            if (!scheduler.awaitTermination(
                    2, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }

        capture();

        synchronized (this) {
            closed = true;
        }

        printSummary();
        exportCsv();
    }
}

