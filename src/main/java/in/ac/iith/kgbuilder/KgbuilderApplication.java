package in.ac.iith.kgbuilder;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;

@SpringBootApplication
public class KgbuilderApplication {

	private static Logger logger = LoggerFactory.getLogger(KgbuilderApplication.class);

	public static void main(String[] args) {
		SpringApplication.run(KgbuilderApplication.class, args);
	}

	@Bean(name = "eventMetricsFile", destroyMethod = "close")
	public AsynchronousFileWriter debugEventsMetrics(@Value("${event.debug.output.dir:run/debug}") String outputDir)
			throws IOException {
		Path outputFilePath = Paths.get(outputDir, "event_metrics.csv").toAbsolutePath();
		AsynchronousFileWriter writer = new AsynchronousFileWriter(outputFilePath, true);
		writer.start();
		if (!writer.fileExists()) {
			writer.write("TimeStamp,EventID,EventType,QueuingDelay(ns),ExecutionTime(ns),TotalTime(ns)\n");
		}
		return writer;
	}

	@Bean(name = "eventInfoFile", destroyMethod = "close")
	public AsynchronousFileWriter debugEventsInfo(@Value("${event.debug.output.dir:run/debug}") String outputDir)
			throws IOException {
		Path outputFilePath = Paths.get(outputDir, "event_info.csv").toAbsolutePath();
		AsynchronousFileWriter writer = new AsynchronousFileWriter(outputFilePath, true);
		writer.start();
		if (!writer.fileExists()) {
			writer.write("TimeStamp,EventID,EventType,EventPhase\n");
		}
		return writer;
	}

	@Bean(name = "push-events-vthread-executor")
	public ExecutorService virtualThreadExecutor() {
		return Executors.newVirtualThreadPerTaskExecutor();
	}
}
