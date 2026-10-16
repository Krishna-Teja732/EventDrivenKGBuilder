package in.ac.iith.kgbuilder.updatehandler;

import java.time.Duration;
import java.util.concurrent.Semaphore;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import org.jctools.queues.varhandle.SpscVarHandleArrayQueue;
import org.springframework.core.retry.RetryException;

import in.ac.iith.kgbuilder.updatehandler.events.Event;

public class EventPipeline {

	private final Logger logger = LogManager.getLogger(this.getClass());

	private final EventQueue eventQueue;

	private final EventExecutionThread eventExecutionThread;

	public EventPipeline(int maxQueueSize) {
		this.eventQueue = new EventQueue(maxQueueSize);
		this.eventExecutionThread = new EventExecutionThread();
		this.eventExecutionThread.start();
	}

	public boolean pushEvent(Event event) {
		boolean added;
		try {
			added = this.eventQueue.add(event);
		} catch (IllegalStateException e) {
			return false;
		}
		return added;
	}

	private class EventExecutionThread extends Thread {

		@Override
		public void run() {
			while (!isInterrupted()) {
				Event event;
				try {
					event = eventQueue.poll();
				} catch (InterruptedException e) {
					break;
				}

				try {
					event.doWorkWithRetries();
				} catch (RetryException e) {
					logger.error("Cannot complete event after retries: ", e);
				} catch (Exception e) {
					logger.error("Uncaught Exception: ", e);
				}
			}
		}

	}

	private class EventQueue {
		private final SpscVarHandleArrayQueue<Event> evQueue;

		private final Semaphore evCount;

		public EventQueue(int maxQueueSize) {
			this.evQueue = new SpscVarHandleArrayQueue<>(maxQueueSize);
			this.evCount = new Semaphore(0);
		}

		public boolean add(Event ev) {
			boolean added;
			try {
				added = this.evQueue.add(ev);
			} catch (IllegalStateException e) {
				return false;
			}

			if (added) {
				this.evCount.release();
			}

			return added;
		}

		public Event poll() throws InterruptedException {
			this.evCount.acquire();
			return this.evQueue.poll();
		}
	}
}
