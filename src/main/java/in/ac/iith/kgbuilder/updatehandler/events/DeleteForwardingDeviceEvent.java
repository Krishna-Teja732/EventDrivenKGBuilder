package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class DeleteForwardingDeviceEvent extends Event {

	private final String forwardingDeviceID;

	public DeleteForwardingDeviceEvent(String forwardingDeviceID, ForwardingDeviceRepository deviceRepository) {
		super(deviceRepository);
		this.forwardingDeviceID = forwardingDeviceID;
	}

	@Override
	public Void execute() {
		deviceRepository.deleteForwardingDevice(forwardingDeviceID);
		return null;
	}

}
