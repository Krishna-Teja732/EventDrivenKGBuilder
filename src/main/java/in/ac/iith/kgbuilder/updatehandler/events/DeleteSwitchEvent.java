package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.List;

import org.springframework.data.util.Pair;

import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class DeleteSwitchEvent extends Event {

	public DeleteSwitchEvent(Long datapathID) {
		super(datapathID);
	}

	@Override
	public void run(ForwardingDeviceRepository switchRepository, boolean debugEnabled,
			List<Pair<String, String>> debugInfo) {
		switchRepository.deleteSwitch(datapathID);
	}

}
