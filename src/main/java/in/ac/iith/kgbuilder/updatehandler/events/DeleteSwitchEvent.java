package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.List;

import org.springframework.data.util.Pair;

import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class DeleteSwitchEvent extends Event {

	public DeleteSwitchEvent(Long datapathID, ForwardingDeviceRepository deviceRepository) {
		super(datapathID, deviceRepository);
	}

	@Override
	public List<Pair<String, String>> execute() {
		deviceRepository.deleteSwitch(datapathID);
		return List.of();
	}

}
