package in.ac.iith.kgbuilder.utils;

import java.util.HashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.LockSupport;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.jctools.queues.SpscLinkedQueue;
import org.jctools.queues.MpscLinkedQueue;

import in.ac.iith.kgbuilder.events.Event;

public class EventExecutionHandler {

	private final MpscLinkedQueue<Event> forwardingDeviceEvents;

	private final HashMap<String, SpscLinkedQueue<Event>> hashIDQueues;

	private final WorkerThread workerThread;

	private final Semaphore maxConcurrentEvents;

	private final Logger logger;

	public EventExecutionHandler(String id, Semaphore maxConcurrentEvents) {
		this.forwardingDeviceEvents = new MpscLinkedQueue<>();
		this.hashIDQueues = new HashMap<>();
		this.workerThread = new WorkerThread(id);
		this.maxConcurrentEvents = maxConcurrentEvents;
		this.logger = LoggerFactory.getLogger(EventExecutionHandler.class);
		workerThread.start();
	}

	public void pushEvent(Event event) {
		forwardingDeviceEvents.add(event);
		LockSupport.unpark(workerThread);
	}

	private class WorkerThread extends Thread {

		WorkerThread(String id) {
			super("EventExecutionThread-" + id);
			this.setPriority(Thread.MIN_PRIORITY);
		}

		@Override
		public void run() {
			while (true) {
				Event ev = forwardingDeviceEvents.poll();
				if (ev == null) {
					LockSupport.park();
					continue;
				}
				String id = ev.computeHashID();
				var q = hashIDQueues.computeIfAbsent(id, (key) -> new SpscLinkedQueue<>());
				ev.setEventQueue(q);
				ev.setMaxConcurrentLimit(maxConcurrentEvents);

				try {
					synchronized (q) {
						q.add(ev);
						if (q.size() == 1) {
							maxConcurrentEvents.acquire();
							Thread.ofVirtual().start(ev);
						}
					}
				} catch (InterruptedException e) {
					break;
				}
			}
		}

	}
}
