package in.ac.iith.kgbuilder.updatehandler;

import java.time.Duration;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import org.jctools.queues.varhandle.SpscVarHandleArrayQueue;
import org.springframework.core.retry.RetryException;

import in.ac.iith.kgbuilder.updatehandler.events.Event;

public class EventPipeline {

	private final Logger logger = LogManager.getLogger(this.getClass());

	private final SpscVarHandleArrayQueue<Event> eventQueue;

	private final EventExecutionThread eventExecutionThread;

	public EventPipeline() {
		this.eventQueue = new SpscVarHandleArrayQueue<>(4096);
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
				Event event = eventQueue.poll();

				if (event == null) {
					try {
						Thread.sleep(Duration.ofMillis(1));
					} catch (InterruptedException e) {
						break;
					}
					continue;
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

}
