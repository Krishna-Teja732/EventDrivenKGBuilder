package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class DeleteFlowRuleEvent extends FlowRuleEvent {

	public DeleteFlowRuleEvent(String forwardingDeviceID,
			int priority,
			FlowRuleDTO flowRuleDTO,
			ForwardingDeviceRepository deviceRepository) {
		super(forwardingDeviceID, priority, flowRuleDTO, deviceRepository);
	}

	@Override
	public Void execute() {
		FlowRule flowRule = this.mapToFlowRule();
		deviceRepository.deleteFlowRuleWithFlowID(forwardingDeviceID,
				priority,
				flowRule.getNodeID());
		return null;
	}

}
