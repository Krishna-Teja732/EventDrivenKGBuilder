package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public class DeleteSwitchEvent implements Event {
	private Long datapathID;

	private OpenFlowSwitchRepository switchOperations;

	@Override
	public void execute() {
		this.switchOperations.deleteSwitch(datapathID);
	}
}
