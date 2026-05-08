package in.ac.iith.kgbuilder.updatehandler.events;

import java.time.Instant;
import java.util.UUID;

import org.springframework.util.StopWatch;
import org.springframework.util.StopWatch.TaskInfo;

import in.ac.iith.kgbuilder.database.GraphQueryHelper;
import in.ac.iith.kgbuilder.database.schema.nodes.ForwardingDevice;

public abstract class Event implements Runnable {

	protected final String eventID;

	protected final StopWatch stopWatch;

	protected GraphQueryHelper graphQueryHelper;

	public Event(GraphQueryHelper graphQueryHelper) {
		this.eventID = UUID.randomUUID().toString();
		this.stopWatch = new StopWatch();
		this.graphQueryHelper = graphQueryHelper;
		this.setEventQueued();
	}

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
