package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.database.GraphQueryHelper;

public class DeleteFlowRuleEvent extends FlowRuleEvent {

	public DeleteFlowRuleEvent(String forwardingDeviceID,
			FlowRuleDTO flowRuleDTO,
			GraphQueryHelper graphQueryHelper) {
		super(forwardingDeviceID, flowRuleDTO, graphQueryHelper);
	}

	@Override
	public void run() {
		graphQueryHelper.deleteFlowRuleUsingFlowRuleID(this.mapToFlowRule());
	}

}
