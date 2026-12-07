
package sortareparalela;

import java.io.IOException;

import org.apache.hadoop.io.IntWritable;
import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

public class HadoopSortMapper extends
        Mapper<LongWritable, Text,
               IntWritable, NullWritable> {

    public enum SortCounter {
        NUMBERS
    }

    private final IntWritable outputKey =
            new IntWritable();

    @Override
    protected void map(
            LongWritable key,
            Text value,
            Context context)
            throws IOException, InterruptedException {

        String line = value.toString().trim();

        // Prima linie a fiecarui fisier
        // contine dimensiunea vectorului.
        if (key.get() == 0) {
            return;
        }

        if (line.isEmpty()) {
            throw new IOException(
                    "Linie goala la offset " + key.get());
        }

        try {

            int number = Integer.parseInt(line);

            outputKey.set(number);

            context.write(
                    outputKey,
                    NullWritable.get());

            context.getCounter(
                    SortCounter.NUMBERS).increment(1);

        } catch (NumberFormatException e) {

            throw new IOException(
                    "Numar invalid la offset "
                    + key.get() + ": " + line,
                    e);
        }
    }
}

