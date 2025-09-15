package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

public class DeleteFlowRuleEvent extends FlowRuleEvent {

	public DeleteFlowRuleEvent(Long datapathID,
			Long tableID,
			int priority,
			FlowRuleDTO flowRuleDTO) {
		super(datapathID, tableID, priority, flowRuleDTO);
	}

	@Override
	public void run(OpenFlowSwitchRepository switchRepository) {
		FlowRule flowRule = this.mapDTOtoFlowRule();
		FlowMatch flowMatch = flowRule.getFlowMatch();
		switchRepository.deleteFlowRuleFromSwitch(datapathID,
				priority,
				tableID,
				flowMatch.getNodeID());
	}

}
