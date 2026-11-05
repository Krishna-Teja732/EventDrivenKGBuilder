package in.ac.iith.kgbuilder.updatehandler;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.ReentrantLock;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import org.jctools.queues.varhandle.SpmcVarHandleArrayQueue;
import org.jctools.queues.varhandle.SpscVarHandleArrayQueue;
import org.springframework.core.retry.RetryException;
import org.springframework.data.util.Pair;

import in.ac.iith.kgbuilder.updatehandler.events.Event;

public class EventPipeline {

	private final Logger logger = LogManager.getLogger(this.getClass());

	private final EventQueue eventQueue;

	private final EventBucket eventBucket;

	private final ComputeIDThread computeIDThread;

	private final EventExecutionThread[] executionThreads;

	private final HashIDLock hashIDLock;

	public EventPipeline(int maxQueueSize, int maxBucketSize) {
		this.eventQueue = new EventQueue(maxQueueSize);
		this.eventBucket = new EventBucket(maxBucketSize);
		this.hashIDLock = new HashIDLock();

		this.computeIDThread = new ComputeIDThread();
		this.computeIDThread.start();

		this.executionThreads = new EventExecutionThread[2];
		for (var thread : this.executionThreads) {
			thread = new EventExecutionThread();
			thread.start();
		}
	}

	public boolean pushEvent(Event event) {
		return this.eventQueue.add(event);
	}

	private class ComputeIDThread extends Thread {

		@Override
		public void run() {
			while (!isInterrupted()) {
				Event event;
				try {
					event = eventQueue.poll();
				} catch (InterruptedException e) {
					break;
				}

				Event ev = eventBucket.addEvent(event.computeHashID(), event);
				if (ev != null) {
					ev.setEventSkipped();
				}
			}
		}

	}

	private class EventExecutionThread extends Thread {

		@Override
		public void run() {
			while (!isInterrupted()) {
				Event event;
				String key;
				try {
					var entry = eventBucket.removeEvent();
					key = entry.getFirst();
					event = entry.getSecond();
				} catch (InterruptedException e) {
					break;
				}

				try {
					hashIDLock.acquire(key);
					event.doWorkWithRetries();
				} catch (RetryException e) {
					logger.error("Cannot complete event after retries: ", e);
				} catch (Exception e) {
					logger.error("Uncaught Exception: ", e);
				} finally {
					hashIDLock.release(key);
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

	private class EventBucket {

		private final ConcurrentHashMap<String, Event> evByID;

		private final SpmcVarHandleArrayQueue<String> evOrder;

		private final Semaphore evCount;

		public EventBucket(int maxBucketSize) {
			this.evByID = new ConcurrentHashMap<>();
			this.evOrder = new SpmcVarHandleArrayQueue<>(maxBucketSize);
			this.evCount = new Semaphore(0);
		}

		public Event addEvent(String hashID, Event event) {
			Event ev = this.evByID.put(hashID, event);
			if (ev == null) {
				this.evOrder.add(hashID);
				this.evCount.release();
			}
			return ev;
		}

		public Pair<String, Event> removeEvent() throws InterruptedException {
			this.evCount.acquire();
			String key = this.evOrder.poll();
			return Pair.of(key, this.evByID.remove(key));
		}
	}

	private class HashIDLock {

		private class Entry {
			final ReentrantLock lock = new ReentrantLock(true);
			int ref = 0;
		}

		private final ConcurrentHashMap<String, Entry> lockByID;

		public HashIDLock() {
			this.lockByID = new ConcurrentHashMap<>();
		}

		public void acquire(String id) {
			Entry e = this.lockByID.compute(id, (key, entry) -> {
				if (entry == null) {
					entry = new Entry();
				}
				entry.ref++;
				return entry;
			});
			e.lock.lock();
		}

		public void release(String id) {
			this.lockByID.compute(id, (key, entry) -> {
				if (entry == null) {
					return null;
				}
				entry.lock.unlock();
				return (--entry.ref) == 0 ? null : entry;
			});
		}
	}

}
