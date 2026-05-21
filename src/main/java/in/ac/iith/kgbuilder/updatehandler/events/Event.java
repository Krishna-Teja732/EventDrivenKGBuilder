package in.ac.iith.kgbuilder.updatehandler.events;

import java.time.Instant;
import java.util.UUID;

import org.neo4j.driver.exceptions.TransientException;
import org.springframework.core.retry.Retryable;
import org.springframework.data.util.Pair;
import org.springframework.util.StopWatch;
import org.springframework.util.StopWatch.TaskInfo;

import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public abstract class Event implements Retryable<Void> {

	protected final String eventID;

	protected final StopWatch stopWatch;

	protected ForwardingDeviceRepository deviceRepository;

	public Event(ForwardingDeviceRepository deviceRepository) {
		this.eventID = UUID.randomUUID().toString();
		this.stopWatch = new StopWatch();
		this.deviceRepository = deviceRepository;
		this.setEventQueued();
	}

	public abstract Void execute() throws TransientException;

	public String getEventID() {
		return eventID;
	}

	public void setEventQueued() {
		stopWatch.start("queued");
	}

	public void setEventExecutionStart() {
		stopWatch.stop();
		stopWatch.start("executing");
	}

	public void setEventComplete() {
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
			result.append(taskInfo.getTimeNanos())
					.append(',');
		}
		return result.append(stopWatch.getTotalTimeNanos()).append('\n').toString();
	}
}
