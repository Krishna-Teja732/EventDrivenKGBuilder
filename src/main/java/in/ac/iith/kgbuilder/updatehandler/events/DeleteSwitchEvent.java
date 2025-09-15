package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

public class DeleteSwitchEvent extends Event {

	public DeleteSwitchEvent(Long datapathID) {
		super(datapathID);
	}

	@Override
	public void run(OpenFlowSwitchRepository switchRepository) {
		switchRepository.deleteSwitch(datapathID);
	}

}
