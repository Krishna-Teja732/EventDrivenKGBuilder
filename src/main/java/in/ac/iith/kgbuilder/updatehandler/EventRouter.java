package in.ac.iith.kgbuilder.updatehandler;

import java.util.NoSuchElementException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import in.ac.iith.kgbuilder.updatehandler.events.Event;

@Component
public class EventRouter {

	private final ConcurrentMap<String, EventPipeline> handlerByID;

	private final int maxQueueSize;

	public EventRouter(@Value("${event.queue.maxsize}") int maxQueueSize) {
		this.maxQueueSize = maxQueueSize;
		handlerByID = new ConcurrentHashMap<>();
	}

	public void createEventPipeline(String handlerID) {
		handlerByID.putIfAbsent(handlerID, new EventPipeline(maxQueueSize));
	}

	public boolean pushEvent(Event event, String handlerID) {
		if (!handlerByID.containsKey(handlerID)) {
			throw new NoSuchElementException("Invalid handlerID, use createEventPipeline() on this ID");
		}

		return handlerByID.get(handlerID).pushEvent(event);
	}

}
