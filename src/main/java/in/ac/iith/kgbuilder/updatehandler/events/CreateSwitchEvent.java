package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

public class CreateSwitchEvent extends Event {

	public CreateSwitchEvent(Long datapathID) {
		super(datapathID);
	}

	@Override
	public void run(OpenFlowSwitchRepository switchRepository) {
		if (switchRepository.existsById(datapathID)) {
			return;
		}
		switchRepository.createSwitch(datapathID);
	}
}
