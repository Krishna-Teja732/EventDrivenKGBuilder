package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class CreateSwitchEvent implements Event {
	private Long datapathID;

	private OpenFlowSwitchRepository switchOperations;

	@Override
	public void execute() {
		if (this.switchOperations.existsById(datapathID)) {
			return;
		}
		this.switchOperations.createSwitch(datapathID);
	}
}
