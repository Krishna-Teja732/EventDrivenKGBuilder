package in.ac.iith.kgbuilder.updatehandler;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.annotation.PostConstruct;
import org.springframework.data.util.Pair;
import org.springframework.stereotype.Service;
import org.springframework.util.StopWatch.TaskInfo;
import org.springframework.beans.factory.annotation.Autowired;

import in.ac.iith.kgbuilder.updatehandler.events.Event;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

@Service
public class EventExecutionHandler {

	@Autowired
	private EventScheduler scheduler;

	@Autowired
	private OpenFlowSwitchRepository openFlowSwitchRepository;

	private final Logger logger = LoggerFactory.getLogger(this.getClass());

	private final int threadCount = Runtime.getRuntime().availableProcessors();

	private final String threadNamePrefix = this.getClass().getSimpleName() + "-thread-";

	private EventExecutionThread[] threadGroup = new EventExecutionThread[threadCount];

	public EventExecutionHandler() {
		for (int threadNum = 1; threadNum <= threadCount; threadNum++) {
			threadGroup[threadNum - 1] = new EventExecutionThread(threadNamePrefix + threadNum);
		}
	}

	private class EventExecutionThread extends Thread {
		private EventScheduler scheduler;

		public EventExecutionThread(String name) {
			super(name);
		}

		public void setScheduler(EventScheduler scheduler) {
			this.scheduler = scheduler;
		}

		@Override
		public void run() {
			while (true) {
				List<Event> events;
				Long queueID = null;
				try {
					Pair<Long, List<Event>> result = scheduler.popEvents();
					queueID = result.getFirst();
					events = result.getSecond();
					for (Event event : events) {
						event.setEventExecutionStart();
						event.run(openFlowSwitchRepository);
						event.setEventComplete();
						logger.info("{}", event.getExecutionTimeSummary());
					}
				} catch (InterruptedException exception) {
					logger.error("Thread interrupted when processing events", exception);
					break;
				} finally {
					scheduler.resumeSchedule(queueID);
				}

			}
		}
	}

	@PostConstruct
	private void startThreads() {
		for (EventExecutionThread thread : threadGroup) {
			thread.setScheduler(scheduler);
			thread.start();
		}
	}

}
