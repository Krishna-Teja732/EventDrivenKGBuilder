package in.ac.iith.kgbuilder.events;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.Semaphore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.jctools.queues.SpscLinkedQueue;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.core.retry.Retryable;
import org.springframework.util.StopWatch;
import org.springframework.util.StopWatch.TaskInfo;

import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;
import in.ac.iith.kgbuilder.database.GraphQueryHelper;

public abstract class Event implements Runnable, Retryable<Void> {

	private final String eventID;

	protected final GraphQueryHelper graphQueryHelper;

	protected final Logger logger;

	private final StopWatch stopWatch;

	private final RetryTemplate retryTemplate;

	private final boolean debugEnabled;

	private final AsynchronousFileWriter eventMetricsWriter;

	private final AsynchronousFileWriter eventInfoWriter;

	private SpscLinkedQueue<Event> queuedEvents;

	private Semaphore maxConcurrentLimit;

	public Event(
			GraphQueryHelper graphQueryHelper,
			RetryTemplate retryTemplate,
			boolean debugEnabled,
			AsynchronousFileWriter eventMetricsWriter,
			AsynchronousFileWriter eventInfoWriter) {
		this.stopWatch = new StopWatch();
		this.setEventQueued();
		this.eventID = UUID.randomUUID().toString();
		this.graphQueryHelper = graphQueryHelper;
		this.retryTemplate = retryTemplate;
		this.debugEnabled = debugEnabled;
		this.eventMetricsWriter = eventMetricsWriter;
		this.eventInfoWriter = eventInfoWriter;
		this.logger = LoggerFactory.getLogger(this.getClass());

		if (debugEnabled) {
			eventInfoWriter.write(String.format("%s,%s,%s,%s\n", Instant.now(), eventID,
					getClass().getSimpleName(), "Queued"));
		}
	}

	@Override
	public void run() {
		if (debugEnabled) {
			eventInfoWriter.write(String.format("%s,%s,%s,%s\n", Instant.now(), eventID,
					getClass().getSimpleName(), "Processing"));
		}

		String eventStatus = "Finished";
		setEventExecutionStart();
		try {
			this.retryTemplate.execute(this);
		} catch (RetryException e) {
			this.logger.error("Event execution failed after retries", e);
			eventStatus = "Failed";
		} catch (Exception e) {
			this.logger.error("Uncaught exeception when running event", e);
			eventStatus = "Failed";
		}
		setEventComplete();

		synchronized (queuedEvents) {
			// Remove itself for the queue
			queuedEvents.remove();

			if (queuedEvents.size() > 0) {
				Thread.ofVirtual().start(queuedEvents.peek());
			} else {
				maxConcurrentLimit.release();
			}
		}

		if (debugEnabled) {
			eventMetricsWriter.write(getExecutionTimeSummary());
			eventInfoWriter.write(String.format("%s,%s,%s,%s\n", Instant.now(), eventID,
					getClass().getSimpleName(), eventStatus));
		}
	}

	public abstract String computeHashID();

	public String getEventID() {
		return eventID;
	}

	public void setEventQueue(SpscLinkedQueue<Event> queue) {
		this.queuedEvents = queue;
	}

	public void setMaxConcurrentLimit(Semaphore maxConcurrentLimit) {
		this.maxConcurrentLimit = maxConcurrentLimit;
	}

	private void setEventQueued() {
		stopWatch.start("queued");
	}

	private void setEventExecutionStart() {
		stopWatch.stop();
		stopWatch.start("executing");
	}

	private void setEventComplete() {
		stopWatch.stop();
	}

	public String getExecutionTimeSummary() {
		StringBuilder result = new StringBuilder();
		result.append(Instant.now().toString())
				.append(',')
				.append(this.getEventID())
				.append(',')
				.append(this.getClass().getSimpleName())
				.append(',');
		for (TaskInfo taskInfo : stopWatch.getTaskInfo()) {
			result.append(taskInfo.getTimeNanos()).append(',');
		}
		return result.append(stopWatch.getTotalTimeNanos()).append('\n').toString();
	}
}
