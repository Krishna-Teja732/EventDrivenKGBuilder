package in.ac.iith.kgbuilder;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.concurrent.Semaphore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.neo4j.kernel.DeadlockDetectedException;

import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;

@SpringBootApplication
public class KgbuilderApplication {

	private static Logger logger = LoggerFactory.getLogger(KgbuilderApplication.class);

	public static void main(String[] args) {
		System.setProperty("java.util.concurrent.ForkJoinPool.common.threadFactory",
				"in.ac.iith.kgbuilder.utils.CustomThreadFactory");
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

	@Bean
	public RetryTemplate retryTemplate(
			@Value("${event.retry.maxtries}") int maxtries,
			@Value("${event.retry.delay}") int delay,
			@Value("${event.retry.jitter}") int jitter,
			@Value("${event.retry.multiplier}") float multiplier,
			@Value("${event.retry.maxdelay}") int maxdelay) {

		return new RetryTemplate(
				RetryPolicy.builder()
						.predicate((exception) -> exception instanceof DeadlockDetectedException)
						.maxRetries(maxtries)
						.delay(Duration.ofMillis(delay))
						.jitter(Duration.ofMillis(jitter))
						.multiplier(multiplier)
						.maxDelay(Duration.ofMillis(maxdelay))
						.build());
	}

	@Bean(name = "maxConcurrentEvents")
	public Semaphore maxConcurrentEvents(@Value("${event.concurrent.max}") int value) {
		return new Semaphore(value, true);
	}
}
