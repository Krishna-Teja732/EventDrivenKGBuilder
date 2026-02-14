package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.List;

import org.springframework.data.util.Pair;

import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class CreateSwitchEvent extends Event {

	public CreateSwitchEvent(Long datapathID, ForwardingDeviceRepository deviceRepository) {
		super(datapathID, deviceRepository);
	}

	@Override
	public List<Pair<String, String>> execute() {
		if (!deviceRepository.existsById(datapathID)) {
			deviceRepository.createSwitch(datapathID);
		}
		return List.of();
	}
}
