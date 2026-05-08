package in.ac.iith.kgbuilder.updatehandler;

import java.util.List;
import java.util.Objects;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import in.ac.iith.kgbuilder.utils.Pair;
import in.ac.iith.kgbuilder.updatehandler.events.Event;

@Service
public class EventScheduler {
	private final EventQueueMap eventQueueMap;

	private final Schedule schedule;

	private final Logger logger;

	public EventScheduler(@Value("${scheduler.fair}") boolean lockIsFair) {
		this.eventQueueMap = new EventQueueMap(lockIsFair);
		this.schedule = new Schedule(lockIsFair);
		this.logger = LoggerFactory.getLogger(this.getClass());
	}

	public void createEventQueue(String queueID) {
		EventQueue queue = new EventQueue(queueID);
		eventQueueMap.put(queueID, queue);
	}

	public boolean pushEvent(String queueID, Event event) throws InterruptedException {
		EventQueue eventQueue = eventQueueMap.get(queueID);
		boolean isAdded = eventQueue.addEvent(event);
		schedule.add(eventQueue);
		return isAdded;
	}

	@Async("push-events-vthread-executor")
	public CompletableFuture<Boolean> pushEventAsync(String queueID, Event event) {
		EventQueue eventQueue = eventQueueMap.get(queueID);
		try {
			boolean isAdded = eventQueue.addEvent(event);
			schedule.add(eventQueue);
			return CompletableFuture.completedFuture(isAdded);
		} catch (InterruptedException e) {
			this.logger.error("Cannot add event to event queue", e);
			return CompletableFuture.failedFuture(e);
		}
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

		public boolean addEvent(Event event) throws InterruptedException {
			if (!this.events.offer(event, 2, TimeUnit.SECONDS)) {
				logger.error("Cannot Add {}: {} to the event queue. Queue is already full",
						event.getClass().getSimpleName(), event.getEventID());
				return false;
			}
			return true;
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

	private class EventQueueMap {
		final HashMap<String, EventQueue> map;

		final ReentrantReadWriteLock mapLock;

		public EventQueueMap(boolean lockIsFair) {
			mapLock = new ReentrantReadWriteLock(lockIsFair);
			map = new HashMap<>();
		}

		public EventQueue get(String queueID) {
			mapLock.readLock().lock();
			try {
				return map.get(queueID);
			} finally {
				mapLock.readLock().unlock();
			}
		}

		public void put(String queueID, EventQueue eventQueue) {
			mapLock.writeLock().lock();
			try {
				if (map.containsKey(queueID)) {
					return;
				}
				map.put(queueID, eventQueue);
			} finally {
				mapLock.writeLock().unlock();
			}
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
