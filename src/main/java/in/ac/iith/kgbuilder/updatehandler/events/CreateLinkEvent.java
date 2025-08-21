package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class CreateLinkEvent implements Event {

	private Long srcDatapathID;
	private Long srcPort;

	private Long dstDatapathID;
	private Long dstPort;

	private OpenFlowSwitchRepository switchOperations;

	@Override
	public void execute() {
		this.switchOperations.createLink(srcDatapathID, srcPort, dstDatapathID, dstPort);
	}
}
