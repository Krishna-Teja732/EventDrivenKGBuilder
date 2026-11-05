package in.ac.iith.kgbuilder.updatehandler.events;

import java.time.Instant;
import java.util.UUID;

import org.neo4j.driver.exceptions.TransientException;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.core.retry.Retryable;
import org.springframework.util.StopWatch;
import org.springframework.util.StopWatch.TaskInfo;

import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;
import in.ac.iith.kgbuilder.utils.AsynchronousLogger;

public abstract class Event implements Retryable<Void> {

	private final String eventID;

	private final StopWatch stopWatch;

	protected final ForwardingDeviceRepository deviceRepository;

	private final AsynchronousLogger metricsLogger;

	private final AsynchronousLogger infoLogger;

	private final RetryTemplate retryTemplate;

	public Event(ForwardingDeviceRepository deviceRepository,
			RetryTemplate retryTemplate,
			AsynchronousLogger metricsLogger,
			AsynchronousLogger infoLogger) {
		this.eventID = UUID.randomUUID().toString();
		this.stopWatch = new StopWatch();
		this.deviceRepository = deviceRepository;
		this.infoLogger = infoLogger;
		this.metricsLogger = metricsLogger;
		this.retryTemplate = retryTemplate;
		this.setEventQueued();
	}

	public abstract String computeHashID();

	protected abstract void doWork() throws TransientException;

	public Void execute() throws TransientException {
		doWork();
		return null;
	}

	public final void doWorkWithRetries() throws RetryException {
		this.setEventExecutionStart();
		boolean completed = false;
		try {
			retryTemplate.execute(this);
			completed = true;
		} finally {
			if (completed) {
				this.setEventComplete();
			} else {
				this.setEventFailed();
			}
		}
	}

	public String getEventID() {
		return eventID;
	}

	private void setEventQueued() {
		infoLogger.write(String.format("%s,%s,%s,%s\n", Instant.now(), getEventID(),
				this.getClass().getSimpleName(), "Queued"));

		stopWatch.start("queued");
	}

	private void setEventExecutionStart() {
		stopWatch.stop();

		infoLogger.write(String.format("%s,%s,%s,%s\n", Instant.now(),
				getEventID(), getClass().getSimpleName(),
				"Processing"));

		stopWatch.start("executing");
	}

	private void setEventComplete() {
		stopWatch.stop();
		infoLogger.write(String.format("%s,%s,%s,%s\n", Instant.now(),
				getEventID(), getClass().getSimpleName(),
				"Finished"));
		metricsLogger.write(getExecutionTimeSummary());
	}

	private void setEventFailed() {
		stopWatch.stop();
		infoLogger.write(String.format("%s,%s,%s,%s\n", Instant.now(),
				getEventID(), getClass().getSimpleName(),
				"Failed"));
		metricsLogger.write(getExecutionTimeSummary());
	}

	public void setEventSkipped() {
		// TODO: Add info to show event was skipped, instead of
		// starting and stopping execution timer
		setEventExecutionStart();
		setEventComplete();
	}

	private String getExecutionTimeSummary() {
		StringBuilder result = new StringBuilder();
		result.append(Instant.now().toString())
				.append(',')
				.append(this.getEventID())
				.append(',')
				.append(this.getClass().getSimpleName())
				.append(',');
		for (TaskInfo taskInfo : stopWatch.getTaskInfo()) {
			result.append(taskInfo.getTimeNanos())
					.append(',');
		}
		return result.append(stopWatch.getTotalTimeNanos()).append('\n').toString();
	}
}
