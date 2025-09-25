package in.ac.iith.kgbuilder.updatehandler;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.util.Pair;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import in.ac.iith.kgbuilder.updatehandler.events.Event;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

@Service
public class EventExecutionHandler {

	private OpenFlowSwitchRepository openFlowSwitchRepository;

	private final Logger logger;

	private final int threadCount;

	private final String threadNamePrefix = this.getClass().getSimpleName() + "-thread-";

	private final EventExecutionThread[] threadGroup;

	public EventExecutionHandler(@Value("${debug:false}") boolean debugEnabled,
			@Autowired EventScheduler eventScheduler,
			@Autowired OpenFlowSwitchRepository openFlowSwitchRepository) {

		this.openFlowSwitchRepository = openFlowSwitchRepository;
		this.threadCount = Runtime.getRuntime().availableProcessors();
		this.logger = LoggerFactory.getLogger(this.getClass());

		this.threadGroup = new EventExecutionThread[threadCount];
		for (int threadNum = 1; threadNum <= threadCount; threadNum++) {
			threadGroup[threadNum - 1] = new EventExecutionThread(threadNamePrefix + threadNum,
					eventScheduler, debugEnabled);
			threadGroup[threadNum - 1].start();
		}
	}

	private class EventExecutionThread extends Thread {
		private final EventScheduler scheduler;

		private final boolean debugEnabled;

		public EventExecutionThread(String name, EventScheduler eventScheduler, boolean debugEnabled) {
			super(name);
			this.debugEnabled = debugEnabled;
			this.scheduler = eventScheduler;
		}

		@Override
		public void run() {
			while (true) {
				List<Event> events;
				Long queueID = null;
				try {
					Pair<Long, List<Event>> result = scheduler.popEvents();
					queueID = result.getFirst();
					executeEvents(result.getSecond());
				} catch (InterruptedException exception) {
					logger.error("Thread interrupted when processing events", exception);
					break;
				} finally {
					scheduler.resumeSchedule(queueID);
				}

			}
		}

		public void executeEvents(List<Event> events) throws InterruptedException {
			for (Event event : events) {
				if (debugEnabled) {
					event.setEventExecutionStart();
				}
				event.run(openFlowSwitchRepository);
				if (debugEnabled) {
					event.setEventComplete();
					logger.info("{}", event.getExecutionTimeSummary());
				}
			}
		}
	}

}
