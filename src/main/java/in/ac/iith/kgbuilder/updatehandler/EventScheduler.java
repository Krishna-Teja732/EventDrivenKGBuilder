package in.ac.iith.kgbuilder.updatehandler;

import java.util.List;
import java.util.Objects;
import java.util.LinkedList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import org.springframework.data.util.Pair;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import in.ac.iith.kgbuilder.updatehandler.events.Event;

@Service
public class EventScheduler {
	private final ConcurrentHashMap<String, EventQueue> eventQueueMap;

	private final Schedule schedule;

	private final Logger logger;

	public EventScheduler(@Value("${scheduler.fair}") boolean lockIsFair) {
		this.eventQueueMap = new ConcurrentHashMap<>();
		this.schedule = new Schedule(lockIsFair);
		this.logger = LogManager.getLogger(this.getClass());
	}

	public boolean pushEvent(String queueID, Event event) {
		EventQueue eventQueue = eventQueueMap.computeIfAbsent(queueID, (key) -> new EventQueue(key));
		boolean isAdded = eventQueue.addEvent(event);
		schedule.add(eventQueue);
		return isAdded;
	}

	public Pair<String, List<Event>> popEvents() throws InterruptedException {
		EventQueue eventQueue = schedule.remove();
		String queueID = eventQueue.queueID;
		return Pair.of(queueID, eventQueue.removeAllEvents());
	}

	public void resumeSchedule(String queueID) {
		EventQueue eventQueue = eventQueueMap.get(queueID);
		schedule.setSchedulabeAndAddQueue(eventQueue);
	}

	private class EventQueue {
		final String queueID;
		final LinkedBlockingQueue<Event> events;
		boolean isSchedulable;
		boolean isScheduled;

		public EventQueue(String queueID) {
			this.queueID = queueID;
			this.events = new LinkedBlockingQueue<>();
			this.isSchedulable = true;
			this.isScheduled = false;
		}

		public boolean addEvent(Event event) {
			boolean added = false;
			try {
				added = this.events.offer(event, 2, TimeUnit.SECONDS);
				if (!added) {
					logger.error("Cannot Add {}: {} to the event queue.",
							event.getClass().getSimpleName(), event.getEventID());
				}
			} catch (InterruptedException e) {
				logger.error("Interrupted when adding event to queue", e);
			}

			return added;
		}

		public List<Event> removeAllEvents() {
			List<Event> result = new LinkedList<>();
			this.events.drainTo(result);
			return result;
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

	private class Schedule {
		final LinkedList<EventQueue> scheduleQueue = new LinkedList<>();

		final ReentrantLock scheduleLock;

		final Condition nonEmptySchedule;

		public Schedule(boolean lockIsFair) {
			scheduleLock = new ReentrantLock(lockIsFair);
			nonEmptySchedule = scheduleLock.newCondition();
		}

		public void add(EventQueue eventQueue) {
			if (eventQueue == null
					|| !eventQueue.isSchedulable
					|| eventQueue.events.isEmpty()
					|| eventQueue.isScheduled) {
				return;
			}
			scheduleLock.lock();
			try {
				scheduleQueue.addLast(eventQueue);
				eventQueue.isScheduled = true;
				nonEmptySchedule.signal();
			} finally {
				scheduleLock.unlock();
			}
		}

		public void setSchedulabeAndAddQueue(EventQueue eventQueue) {
			scheduleLock.lock();
			try {
				eventQueue.isSchedulable = true;
				add(eventQueue);
			} finally {
				scheduleLock.unlock();
			}
		}

		public EventQueue remove() throws InterruptedException {
			EventQueue eventQueue;
			scheduleLock.lock();
			try {
				while (scheduleQueue.isEmpty()) {
					nonEmptySchedule.await();
				}
				eventQueue = scheduleQueue.removeFirst();
				eventQueue.isScheduled = false;
				eventQueue.isSchedulable = false;
			} finally {
				scheduleLock.unlock();
			}
			return eventQueue;
		}
	}

}
