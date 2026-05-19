package in.ac.iith.kgbuilder.utils;

import java.util.concurrent.locks.LockSupport;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.jctools.queues.MpscLinkedQueue;

import in.ac.iith.kgbuilder.events.Event;

public class EventExecutionHandler {

	private final MpscLinkedQueue<Event> forwardingDeviceEvents;

	private final WorkerThread workerThread;

	private final Logger logger;

	public EventExecutionHandler(String id) {
		this.forwardingDeviceEvents = new MpscLinkedQueue<>();
		this.workerThread = new WorkerThread(id);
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
		}

		@Override
		public void run() {
			while (true) {
				Event ev = forwardingDeviceEvents.poll();
				if (ev == null) {
					LockSupport.park();
					continue;
				}
				ev.computeID();
				ev.run();
			}
		}

	}
}
