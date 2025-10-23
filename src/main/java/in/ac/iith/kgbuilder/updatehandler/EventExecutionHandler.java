package in.ac.iith.kgbuilder.updatehandler;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.util.Pair;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;

import in.ac.iith.kgbuilder.updatehandler.events.Event;
import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

@Service
public class EventExecutionHandler {

	private OpenFlowSwitchRepository openFlowSwitchRepository;

	private final Logger logger;

	private final int threadCount;

	private final String threadNamePrefix = this.getClass().getSimpleName() + "-thread-";

	private final EventExecutionThread[] threadGroup;

	public EventExecutionHandler(@Value("${event.debug:false}") boolean debugEnabled,
			@Autowired EventScheduler eventScheduler,
			@Autowired OpenFlowSwitchRepository openFlowSwitchRepository,
			@Autowired @Qualifier("eventMetricsFile") AsynchronousFileWriter eventMetricsWriter,
			@Autowired @Qualifier("eventInfoFile") AsynchronousFileWriter eventInfoWriter,
			@Autowired @Qualifier("nodeInfoFile") AsynchronousFileWriter nodeInfoWriter) {

		this.openFlowSwitchRepository = openFlowSwitchRepository;
		this.threadCount = Runtime.getRuntime().availableProcessors();
		this.logger = LoggerFactory.getLogger(this.getClass());

		this.threadGroup = new EventExecutionThread[threadCount];
		for (int threadNum = 1; threadNum <= threadCount; threadNum++) {
			threadGroup[threadNum - 1] = new EventExecutionThread(threadNamePrefix + threadNum,
					eventScheduler, debugEnabled, eventMetricsWriter, eventInfoWriter,
					nodeInfoWriter);
			threadGroup[threadNum - 1].start();
		}
	}

	private class EventExecutionThread extends Thread {
		private final EventScheduler scheduler;

		private final boolean debugEnabled;

		private final AsynchronousFileWriter eventMetrics;

		private final AsynchronousFileWriter eventInfo;

		private final AsynchronousFileWriter nodeInfo;

		public EventExecutionThread(String name, EventScheduler eventScheduler, boolean debugEnabled,
				AsynchronousFileWriter eventMetrics, AsynchronousFileWriter eventInfo,
				AsynchronousFileWriter nodeInfo) {
			super(name);
			this.debugEnabled = debugEnabled;
			this.scheduler = eventScheduler;
			this.eventMetrics = eventMetrics;
			this.eventInfo = eventInfo;
			this.nodeInfo = nodeInfo;
		}

		@Override
		public void run() {
			while (true) {
				Long queueID = null;
				try {
					Pair<Long, List<Event>> result = scheduler.popEvents();
					queueID = result.getFirst();
					executeEvents(result.getSecond());
				} catch (InterruptedException exception) {
					logger.error("Thread interrupted when processing events", exception);
					break;
				} catch (IOException exception) {
					logger.warn("Cannot write debug output to file", exception);
				} finally {
					scheduler.resumeSchedule(queueID);
				}
			}
		}

		public void executeEvents(List<Event> events) throws InterruptedException, IOException {
			List<Pair<String, String>> debugInfo = new ArrayList<>();
			for (Event event : events) {
				if (debugEnabled) {
					eventInfo.write(String.format("%s,%s,%s,%s\n", Instant.now(),
							event.getEventID(), event.getClass().getSimpleName(),
							"Processing"));
				}
				event.setEventExecutionStart();
				event.run(openFlowSwitchRepository, debugEnabled, debugInfo);
				event.setEventComplete();
				if (debugEnabled) {
					eventMetrics.write(event.getExecutionTimeSummary());
					Instant instant = Instant.now();
					eventInfo.write(String.format("%s,%s,%s,%s\n", instant,
							event.getEventID(), event.getClass().getSimpleName(),
							"Finished"));
					nodeInfo.write(debugInfo.stream()
							.map(InfoLine -> String.format("%s,%s,%s,%s\n", instant,
									event.getEventID(), InfoLine.getFirst(),
									InfoLine.getSecond()))
							.collect(Collectors.toList()));
					debugInfo.clear();
				}
			}
		}
	}

}
