package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.GraphQueryHelper;
import in.ac.iith.kgbuilder.database.schema.nodes.ForwardingDevice;

public class CreateForwardingDeviceEvent extends Event {
	private final ForwardingDevice forwardingDevice;

	public CreateForwardingDeviceEvent(String forwardingDeviceID, GraphQueryHelper graphQueryHelper) {
		super(graphQueryHelper);
		this.forwardingDevice = new ForwardingDevice(forwardingDeviceID);
	}

	@Override
	public void run() {
		graphQueryHelper.createForwardingDevice(forwardingDevice);
	}
}
