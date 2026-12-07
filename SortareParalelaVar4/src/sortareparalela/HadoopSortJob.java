
package sortareparalela;

import java.io.IOException;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.IntWritable;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.input.TextInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.TextOutputFormat;

public class HadoopSortJob {

    public record HadoopJobResult(
            String inputPath,
            String outputPath,
            int reducers,
            long elementCount,
            long durationNs) {

        public double getMilliseconds() {
            return durationNs / 1_000_000.0;
        }

        public double getSeconds() {
            return durationNs / 1_000_000_000.0;
        }

        public double getMinutes() {
            return durationNs / 60_000_000_000.0;
        }
    }

    public static HadoopJobResult run(
            String inputPath,
            String outputPath,
            int reducers,
            boolean localMode)
            throws IOException, InterruptedException,
                   ClassNotFoundException {

        if (reducers < 1 || reducers > 32) {
            throw new IllegalArgumentException(
                    "Numarul de Reducer-e trebuie sa fie 1-32.");
        }

        Configuration conf = new Configuration();

        if (localMode) {
            conf.set(
                    "mapreduce.framework.name", "local");

            conf.set(
                    "fs.defaultFS", "file:///");
        }

        Job job = Job.getInstance(
                conf, "Sortare paralela - Hadoop MapReduce");

        job.setJarByClass(HadoopSortJob.class);

        job.setMapperClass(HadoopSortMapper.class);
        job.setReducerClass(HadoopSortReducer.class);

        job.setPartitionerClass(
                HadoopRangePartitioner.class);

        job.setMapOutputKeyClass(IntWritable.class);
        job.setMapOutputValueClass(NullWritable.class);

        job.setOutputKeyClass(IntWritable.class);
        job.setOutputValueClass(NullWritable.class);

        job.setInputFormatClass(TextInputFormat.class);
        job.setOutputFormatClass(TextOutputFormat.class);

        job.setNumReduceTasks(reducers);

        Path input = new Path(inputPath);
        Path output = new Path(outputPath);

        FileSystem fs = output.getFileSystem(conf);

        if (!input.getFileSystem(conf).exists(input)) {
            throw new IOException(
                    "Fisierul de input nu exista: "
                    + inputPath);
        }

        if (fs.exists(output)) {
            throw new IOException(
                    "Folderul de output exista deja: "
                    + outputPath);
        }

        FileInputFormat.addInputPath(job, input);
        FileOutputFormat.setOutputPath(job, output);

        System.out.println();
        System.out.println("========== HADOOP MAPREDUCE ==========");
        System.out.println("Input: " + inputPath);
        System.out.println("Output: " + outputPath);
        System.out.println("Reducere: " + reducers);
        System.out.println(
                "Mod: " + (localMode ? "Local" : "Cluster"));

        long start = System.nanoTime();

        boolean success = job.waitForCompletion(true);

        long duration = System.nanoTime() - start;

        if (!success) {
            throw new IOException(
                    "Jobul Hadoop nu s-a finalizat cu succes.");
        }

        long elements = job.getCounters()
                .findCounter(
                        HadoopSortMapper.SortCounter.NUMBERS)
                .getValue();

        HadoopJobResult result =
                new HadoopJobResult(
                        inputPath,
                        outputPath,
                        reducers,
                        elements,
                        duration);

        System.out.println();
        System.out.println("Job finalizat cu succes.");

        System.out.println(
                "Elemente procesate: " + elements);

        System.out.printf(
                "Timp total: %.3f ms%n",
                result.getMilliseconds());

        System.out.printf(
                "Timp total: %.3f secunde%n",
                result.getSeconds());

        System.out.printf(
                "Timp total: %.5f minute%n",
                result.getMinutes());

        return result;
    }

    // Punct de intrare separat pentru hadoop jar.
    public static void main(String[] args) throws Exception {

        if (args.length < 2 || args.length > 3) {
            System.out.println(
                    "Utilizare: HadoopSortJob "
                    + "<input> <output> [reducers]");
            return;
        }

        int reducers = args.length == 3
                ? Integer.parseInt(args[2]) : 1;

        run(args[0], args[1], reducers, false);
    }
}

