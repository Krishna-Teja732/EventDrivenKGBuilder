package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class DeleteLinkEvent implements Event {

	private Long srcDatapathID;
	private Long srcPort;

	private Long dstDatapathID;
	private Long dstPort;

	private OpenFlowSwitchRepository switchOperations;

	@Override
	public void execute() {
		this.switchOperations.deleteLink(srcDatapathID, srcPort, dstDatapathID, dstPort);
	}
}
