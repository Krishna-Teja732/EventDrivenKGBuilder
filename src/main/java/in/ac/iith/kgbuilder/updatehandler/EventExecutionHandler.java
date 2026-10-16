package in.ac.iith.kgbuilder.updatehandler;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import org.springframework.data.util.Pair;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.core.retry.RetryPolicy;
import org.neo4j.driver.exceptions.TransientException;
import jakarta.annotation.PreDestroy;

import in.ac.iith.kgbuilder.updatehandler.events.Event;
import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;

@Service
public class EventExecutionHandler {

	private final Logger logger = LogManager.getLogger(this.getClass());

	private final AtomicInteger threadCount = new AtomicInteger(1);

	private final String threadNamePrefix = this.getClass().getSimpleName() + "-thread-";

	private final List<EventExecutionThread> threadGroup = new ArrayList<>();

	private final RetryTemplate retryTemplate;

	private final boolean debugEnabled;

	private final EventScheduler eventScheduler;

	private final AsynchronousFileWriter eventMetricsWriter;

	private final AsynchronousFileWriter eventInfoWriter;

	public EventExecutionHandler(
			@Value("${event.debug:false}") boolean debugEnabled,
			@Autowired EventScheduler eventScheduler,
			@Autowired @Qualifier("eventMetricsFile") AsynchronousFileWriter eventMetricsWriter,
			@Autowired @Qualifier("eventInfoFile") AsynchronousFileWriter eventInfoWriter,
			@Value("${event.retry.maxtries}") int maxtries,
			@Value("${event.retry.delay}") int delay,
			@Value("${event.retry.jitter}") int jitter,
			@Value("${event.retry.multiplier}") float multiplier,
			@Value("${event.retry.maxdelay}") int maxdelay) {
		this.debugEnabled = debugEnabled;
		this.eventScheduler = eventScheduler;
		this.eventMetricsWriter = eventMetricsWriter;
		this.eventInfoWriter = eventInfoWriter;

		this.retryTemplate = new RetryTemplate(
				RetryPolicy.builder()
						.predicate((exception) -> exception
								.getCause() instanceof TransientException)
						.maxRetries(maxtries)
						.delay(Duration.ofMillis(delay))
						.jitter(Duration.ofMillis(jitter))
						.multiplier(multiplier)
						.maxDelay(Duration.ofMillis(maxdelay))
						.build());
	}

	public void createNewThread() {
		EventExecutionThread thread = new EventExecutionThread(
				threadNamePrefix + this.threadCount.getAndIncrement());
		thread.start();
		threadGroup.add(thread);
	}

	@PreDestroy
	private void stopThreads() {
		for (EventExecutionThread thread : threadGroup) {
			thread.interrupt();
		}
	}

	private class EventExecutionThread extends Thread {
		public EventExecutionThread(String name) {
			super(name);
		}

		@Override
		public void run() {
			while (!isInterrupted()) {
				Pair<String, List<Event>> result = null;
				String queueID = null;
				try {
					result = eventScheduler.popEvents();
					queueID = result.getFirst();
				} catch (InterruptedException e) {
					this.interrupt();
					break;
				}

				for (Event event : result.getSecond()) {
					try {
						executeEvent(event);
					} catch (RetryException e) {
						logger.error("Cannot complete event after retries: ", e);
					} catch (Exception e) {
						logger.error("Uncaught Exception: ", e);
					}
				}
				eventScheduler.resumeSchedule(queueID);
			}
		}

		public void executeEvent(Event event) throws RetryException {
			if (debugEnabled) {
				eventInfoWriter.write(String.format("%s,%s,%s,%s\n", Instant.now(),
						event.getEventID(), event.getClass().getSimpleName(),
						"Processing"));
			}

			event.setEventExecutionStart();
			retryTemplate.execute(event);
			event.setEventComplete();

			if (debugEnabled) {
				eventMetricsWriter.write(event.getExecutionTimeSummary());
				Instant instant = Instant.now();
				eventInfoWriter.write(String.format("%s,%s,%s,%s\n", instant,
						event.getEventID(), event.getClass().getSimpleName(),
						"Finished"));
			}
		}
	}

}
