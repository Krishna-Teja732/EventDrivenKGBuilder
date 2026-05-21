package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class CreateHostEvent extends Event {

	private final HostDTO hostDTO;

	public CreateHostEvent(HostDTO hostDTO, ForwardingDeviceRepository deviceRepository) {
		super(deviceRepository);
		this.hostDTO = hostDTO;
	}

	@Override
	public Void execute() {
		deviceRepository.createHost(
				hostDTO.mac_address(),
				hostDTO.port().forwardingDeviceID(),
				hostDTO.port().port_no());

		return null;
	}
}
