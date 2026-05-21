package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class CreateForwardingDeviceEvent extends Event {

	private final String forwardingDeviceID;

	public CreateForwardingDeviceEvent(String forwardingDeviceID, ForwardingDeviceRepository deviceRepository) {
		super(deviceRepository);
		this.forwardingDeviceID = forwardingDeviceID;
	}

	@Override
	public Void execute() {
		if (!deviceRepository.existsById(forwardingDeviceID)) {
			deviceRepository.createForwardingDevice(forwardingDeviceID);
		}
		return null;
	}
}
