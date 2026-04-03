package in.ac.iith.kgbuilder.updatehandler;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

@Service
public class EventExecutionHandler {

	private final Logger logger = LoggerFactory.getLogger(this.getClass());

	private final AtomicInteger threadCount = new AtomicInteger(1);

	private final String threadNamePrefix = this.getClass().getSimpleName() + "-thread-";

	private final List<EventExecutionThread> threadGroup = new ArrayList<>();

	private final RetryTemplate retryTemplate;

	private final boolean debugEnabled;

	private final EventScheduler eventScheduler;

	private final AsynchronousFileWriter eventMetricsWriter;

	private final AsynchronousFileWriter eventInfoWriter;

	private final AsynchronousFileWriter nodeInfoWriter;

	public EventExecutionHandler(
			@Value("${event.debug:false}") boolean debugEnabled,
			@Autowired EventScheduler eventScheduler,
			@Autowired @Qualifier("eventMetricsFile") AsynchronousFileWriter eventMetricsWriter,
			@Autowired @Qualifier("eventInfoFile") AsynchronousFileWriter eventInfoWriter,
			@Autowired @Qualifier("nodeInfoFile") AsynchronousFileWriter nodeInfoWriter,
			@Value("${event.retry.maxtries}") int maxtries,
			@Value("${event.retry.delay}") int delay,
			@Value("${event.retry.jitter}") int jitter,
			@Value("${event.retry.multiplier}") float multiplier,
			@Value("${event.retry.maxdelay}") int maxdelay) {
		this.debugEnabled = debugEnabled;
		this.eventScheduler = eventScheduler;
		this.eventMetricsWriter = eventMetricsWriter;
		this.eventInfoWriter = eventInfoWriter;
		this.nodeInfoWriter = nodeInfoWriter;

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
				Pair<Long, List<Event>> result = null;
				Long queueID = null;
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
			List<Pair<String, String>> debugInfo = retryTemplate.execute(event);
			event.setEventComplete();

			if (debugEnabled) {
				eventMetricsWriter.write(event.getExecutionTimeSummary());
				Instant instant = Instant.now();
				eventInfoWriter.write(String.format("%s,%s,%s,%s\n", instant,
						event.getEventID(), event.getClass().getSimpleName(),
						"Finished"));
				nodeInfoWriter.write(debugInfo.stream()
						.map(InfoLine -> String.format("%s,%s,%s,%s\n", instant,
								event.getEventID(), InfoLine.getFirst(),
								InfoLine.getSecond()))
						.collect(Collectors.toList()));
			}
		}
	}

}
