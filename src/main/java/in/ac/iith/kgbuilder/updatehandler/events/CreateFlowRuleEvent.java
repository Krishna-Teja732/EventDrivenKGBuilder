package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.Map;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.database.GraphQueryHelper;

public class CreateFlowRuleEvent extends FlowRuleEvent {

	public CreateFlowRuleEvent(String forwardingDeviceID, FlowRuleDTO flowRuleDTO,
			GraphQueryHelper graphQueryHelper) {
		super(forwardingDeviceID, flowRuleDTO, graphQueryHelper);
	}

	@Override
	public void run() {
		graphQueryHelper.createFlowRule(mapToFlowRule());
	}

}
