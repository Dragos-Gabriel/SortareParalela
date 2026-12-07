
package sortareparalela;

import java.io.IOException;

import org.apache.hadoop.io.IntWritable;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.mapreduce.Reducer;

public class HadoopSortReducer extends
        Reducer<IntWritable, NullWritable,
                IntWritable, NullWritable> {

    @Override
    protected void reduce(
            IntWritable key,
            Iterable<NullWritable> values,
            Context context)
            throws IOException, InterruptedException {

        // Pentru fiecare aparitie a numarului,
        // scriem o linie in output.
        for (NullWritable ignored : values) {

            context.write(
                    key,
                    NullWritable.get());
        }
    }
}

