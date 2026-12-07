
package sortareparalela;

import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryUsage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public class JmxMemoryMonitor {

    private JmxMemoryMonitor() {
    }

    public static long getHeapUsed() {
        return ManagementFactory.getMemoryMXBean()
                .getHeapMemoryUsage().getUsed();
    }

    public static long getHeapMax() {
        return ManagementFactory.getMemoryMXBean()
                .getHeapMemoryUsage().getMax();
    }

    public static long getNonHeapUsed() {
        return ManagementFactory.getMemoryMXBean()
                .getNonHeapMemoryUsage().getUsed();
    }

    public static long getGcCount() {
        long total = 0;

        for (GarbageCollectorMXBean gc :
                ManagementFactory.getGarbageCollectorMXBeans()) {

            if (gc.getCollectionCount() >= 0) {
                total += gc.getCollectionCount();
            }
        }

        return total;
    }

    public static long getGcTime() {
        long total = 0;

        for (GarbageCollectorMXBean gc :
                ManagementFactory.getGarbageCollectorMXBeans()) {

            if (gc.getCollectionTime() >= 0) {
                total += gc.getCollectionTime();
            }
        }

        return total;
    }

    public static double toMiB(long bytes) {
        return bytes / (1024.0 * 1024.0);
    }

    private static String format(long bytes) {
        if (bytes < 0) {
            return "Nedisponibil";
        }

        return String.format(
                Locale.US, "%.2f MiB", toMiB(bytes));
    }

    public static String createReport() {

        StringBuilder sb = new StringBuilder();

        MemoryMXBean bean =
                ManagementFactory.getMemoryMXBean();

        MemoryUsage heap = bean.getHeapMemoryUsage();
        MemoryUsage nonHeap = bean.getNonHeapMemoryUsage();

        sb.append("========== RAPORT JMX ==========\n\n");

        sb.append("MEMORIE HEAP\n");
        sb.append("Utilizata: ")
          .append(format(heap.getUsed())).append("\n");
        sb.append("Alocata JVM: ")
          .append(format(heap.getCommitted())).append("\n");
        sb.append("Maxima: ")
          .append(format(heap.getMax())).append("\n");

        if (heap.getMax() > 0) {
            double percentage =
                    100.0 * heap.getUsed() / heap.getMax();

            sb.append(String.format(
                    Locale.US,
                    "Procent utilizare: %.2f%%%n",
                    percentage));
        }

        sb.append("\nMEMORIE NON-HEAP\n");
        sb.append("Utilizata: ")
          .append(format(nonHeap.getUsed())).append("\n");
        sb.append("Alocata: ")
          .append(format(nonHeap.getCommitted())).append("\n");

        sb.append("\nMEMORY POOLS\n");

        List<MemoryPoolMXBean> pools =
                ManagementFactory.getMemoryPoolMXBeans();

        for (MemoryPoolMXBean pool : pools) {

            MemoryUsage usage = pool.getUsage();

            if (usage == null) {
                continue;
            }

            sb.append("\n").append(pool.getName());
            sb.append("\nTip: ").append(pool.getType());
            sb.append("\nUtilizata: ")
              .append(format(usage.getUsed()));
            sb.append("\nMaxima: ")
              .append(format(usage.getMax()));

            MemoryUsage peak = pool.getPeakUsage();

            if (peak != null) {
                sb.append("\nVarf istoric pool: ")
                  .append(format(peak.getUsed()));
            }

            sb.append("\n");
        }

        sb.append("\nGARBAGE COLLECTION\n");

        for (GarbageCollectorMXBean gc :
                ManagementFactory.getGarbageCollectorMXBeans()) {

            sb.append("\nCollector: ")
              .append(gc.getName());

            sb.append("\nNumar colectari: ")
              .append(gc.getCollectionCount());

            sb.append("\nTimp colectare: ")
              .append(gc.getCollectionTime())
              .append(" ms\n");
        }

        sb.append("\nTotal colectari cunoscute: ")
          .append(getGcCount());

        sb.append("\nTimp GC cumulat: ")
          .append(getGcTime()).append(" ms\n");

        sb.append("\n================================\n");

        return sb.toString();
    }

    public static void printReport() {
        System.out.println(createReport());
    }

    public static void saveReport(String fileName)
            throws IOException {

        Path path = Path.of(fileName);

        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }

        Files.writeString(path, createReport());

        System.out.println(
                "Raport JMX salvat: " + path.toAbsolutePath());
    }
}

