package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.List;

import org.springframework.data.util.Pair;

import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class CreateHostEvent extends Event {

	private HostDTO hostDTO;

	public CreateHostEvent(Long datapathID, HostDTO hostDTO, ForwardingDeviceRepository deviceRepository) {
		super(datapathID, deviceRepository);
		this.hostDTO = hostDTO;
	}

	@Override
	public List<Pair<String, String>> execute() {
		deviceRepository.createHost(
				hostDTO.mac_address(),
				hostDTO.port().datapathID(),
				hostDTO.port().port_no());

		return List.of();
	}
}
