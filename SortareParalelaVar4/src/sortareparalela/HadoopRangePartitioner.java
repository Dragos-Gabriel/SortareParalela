package sortareparalela;

import org.apache.hadoop.io.IntWritable;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.mapreduce.Partitioner;

public class HadoopRangePartitioner extends
        Partitioner<IntWritable, NullWritable> {

    @Override
    public int getPartition(
            IntWritable key,
            NullWritable value,
            int numberOfPartitions) {

        if (numberOfPartitions <= 1) {
            return 0;
        }

        // Interval optimizat pentru generatorul proiectului.
        // Valorile din afara intervalului sunt distribuite
        // la prima sau ultima partitie.
        long min = 0;
        long max = 999_999;

        long number = key.get();
        long range = max - min + 1;

        long partition =
                (number - min) * numberOfPartitions / range;

        if (partition < 0) {
            return 0;
        }

        if (partition >= numberOfPartitions) {
            return numberOfPartitions - 1;
        }

        return (int) partition;
    }
}
