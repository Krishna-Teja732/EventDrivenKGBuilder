package in.ac.iith.kgbuilder.updatehandler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.HashMap;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import in.ac.iith.kgbuilder.updatehandler.events.Event;

@Service
public class EventScheduler {
	@Value("${scheduler.isFair}")
	private boolean lockIsFair;

	private HashMap<Long, LinkedList<Event>> eventQueueMap = new HashMap<>();

	private LinkedList<LinkedList<Event>> scheduleList = new LinkedList<>();

	private final ReentrantLock lock = new ReentrantLock(lockIsFair);

	private final Condition nonEmptySchedule = lock.newCondition();

	private final Logger logger = LoggerFactory.getLogger(this.getClass());

	public void createEventQueue(Long datapathID) throws InterruptedException {
		lock.lock();
		try {
			if (eventQueueMap.containsKey(datapathID)) {
				logger.warn("Duplicate Create Switch event sent");
				return;
			}
			LinkedList<Event> queue = new LinkedList<>();
			eventQueueMap.put(datapathID, queue);
		} finally {
			lock.unlock();
		}
	}

	public void pushEvent(Long datapathID, Event event) throws NullPointerException, InterruptedException {
		lock.lock();
		try {
			LinkedList<Event> queue = eventQueueMap.get(datapathID);
			queue.addLast(event);
			if (queue.size() == 1) {
				scheduleList.addLast(queue);
			}
			nonEmptySchedule.signal();
		} finally {
			lock.unlock();
		}
	}

	public LinkedList<Event> popEvents() throws InterruptedException {
		LinkedList<Event> events = new LinkedList<>();
		lock.lock();
		try {
			while (scheduleList.isEmpty()) {
				nonEmptySchedule.await();
			}
			LinkedList<Event> eventQueue = scheduleList.removeFirst();
			events.addAll(eventQueue);
			eventQueue.clear();
		} finally {
			lock.unlock();
		}
		return events;
	}

}
