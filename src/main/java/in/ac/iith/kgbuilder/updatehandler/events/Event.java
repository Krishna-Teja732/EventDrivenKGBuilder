package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.UUID;

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

public abstract class Event {

	protected Long datapathID;

	protected final String eventID = UUID.randomUUID().toString();

	public Event(Long datapathID) {
		this.datapathID = datapathID;
	}

	public String getEventID() {
		return eventID;
	}

	public Long getDatapathID() {
		return datapathID;
	}

	abstract public void run(OpenFlowSwitchRepository switchRepository);
}
