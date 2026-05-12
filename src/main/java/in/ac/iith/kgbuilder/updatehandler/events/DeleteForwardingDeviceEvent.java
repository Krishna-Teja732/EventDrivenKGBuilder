package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.GraphQueryHelper;
import in.ac.iith.kgbuilder.database.schema.nodes.ForwardingDevice;

public class DeleteForwardingDeviceEvent extends Event {

	private final ForwardingDevice forwardingDevice;

	public DeleteForwardingDeviceEvent(String forwardingDeivceID, GraphQueryHelper graphQueryHelper) {
		super(graphQueryHelper);
		this.forwardingDevice = new ForwardingDevice(forwardingDeivceID);
	}

	@Override
	public void run() {
		graphQueryHelper.deleteFowardingDevice(forwardingDevice);
	}

}
