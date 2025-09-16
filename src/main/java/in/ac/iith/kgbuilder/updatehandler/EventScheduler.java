package in.ac.iith.kgbuilder.updatehandler;

import java.util.List;
import java.util.Objects;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.util.Pair;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import in.ac.iith.kgbuilder.updatehandler.events.Event;

@Service
public class EventScheduler {
	@Value("${scheduler.isFair}")
	private boolean lockIsFair;

	private HashMap<Long, EventQueue> eventQueueMap = new HashMap<>();

	private LinkedList<EventQueue> scheduleList = new LinkedList<>();

	private final ReentrantLock lock = new ReentrantLock(lockIsFair);

	private final Condition nonEmptySchedule = lock.newCondition();

	private final Logger logger = LoggerFactory.getLogger(this.getClass());

	public void createEventQueue(Long queueID, Event event) throws InterruptedException {
		EventQueue queue = new EventQueue(queueID);
		lock.lock();
		try {
			if (eventQueueMap.containsKey(queueID)) {
				return;
			}
			eventQueueMap.put(queueID, queue);
			queue.events.addLast(event);
			scheduleList.addLast(queue);
			nonEmptySchedule.signal();
		} finally {
			lock.unlock();
		}
	}

	public void pushEvent(Long queueID, Event event) throws NullPointerException, InterruptedException {
		lock.lock();
		try {
			EventQueue queue = eventQueueMap.get(queueID);
			queue.events.addLast(event);
		} finally {
			lock.unlock();
		}
	}

	public Pair<Long, List<Event>> popEvents() throws InterruptedException {
		List<Event> events = new LinkedList<>();
		Long queueID = null;
		lock.lock();
		try {
			while (scheduleList.isEmpty()) {
				nonEmptySchedule.await();
			}
			EventQueue eventQueue = scheduleList.removeFirst();
			queueID = eventQueue.queueID;
			events.addAll(eventQueue.events);
			eventQueue.events.clear();
		} finally {
			lock.unlock();
		}
		return Pair.of(queueID, events);
	}

	public void scheduleQueue(Long queueID) {
		lock.lock();
		try {
			EventQueue eventQueue = eventQueueMap.get(queueID);
			if (eventQueue == null) {
				return;
			}
			scheduleList.addLast(eventQueue);
			nonEmptySchedule.signal();
		} finally {
			lock.unlock();
		}
	}

	private class EventQueue {
		public final Long queueID;
		public final LinkedList<Event> events;

		public EventQueue(Long queueID) {
			this.queueID = queueID;
			this.events = new LinkedList<>();
		}

		@Override
		public boolean equals(Object obj) {
			if (!(obj instanceof EventQueue)) {
				return false;
			}
			EventQueue queue = (EventQueue) obj;
			return Objects.equals(this.queueID, queue.queueID);
		}

		@Override
		public int hashCode() {
			return Objects.hash(queueID);
		}
	}
}
