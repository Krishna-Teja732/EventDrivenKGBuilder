package in.ac.iith.kgbuilder.updatehandler.events;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.util.Pair;
import org.springframework.util.StopWatch;
import org.springframework.util.StopWatch.TaskInfo;

import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public abstract class Event {

	protected Long datapathID;

	protected final String eventID;

	protected final StopWatch stopWatch;

	public Event(Long datapathID) {
		this.datapathID = datapathID;
		this.eventID = UUID.randomUUID().toString();
		this.stopWatch = new StopWatch();
		this.setEventQueued();
	}

	public String getEventID() {
		return eventID;
	}

	public Long getDatapathID() {
		return datapathID;
	}

	abstract public void run(ForwardingDeviceRepository switchRepository, boolean debugEnabled,
			List<Pair<String, String>> debugInfo);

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
