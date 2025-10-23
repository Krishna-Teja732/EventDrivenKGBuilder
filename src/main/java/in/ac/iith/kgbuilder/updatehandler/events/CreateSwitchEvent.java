package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.List;

import org.springframework.data.util.Pair;

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

public class CreateSwitchEvent extends Event {

	public CreateSwitchEvent(Long datapathID) {
		super(datapathID);
	}

	@Override
	public void run(OpenFlowSwitchRepository switchRepository, boolean debugEnabled,
			List<Pair<String, String>> debugInfo) {
		if (switchRepository.existsById(datapathID)) {
			return;
		}
		switchRepository.createSwitch(datapathID);
	}
}
