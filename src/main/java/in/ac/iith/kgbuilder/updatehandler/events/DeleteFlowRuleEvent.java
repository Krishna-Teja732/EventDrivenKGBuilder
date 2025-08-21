package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;

import lombok.experimental.SuperBuilder;

@SuperBuilder
public class DeleteFlowRuleEvent extends FlowRuleEvent {

	@Override
	public void execute() {
		FlowRule flowRule = this.mapDTOtoFlowRule();
		FlowMatch flowMatch = flowRule.getFlowMatch();
		this.switchOperations.deleteFlowRuleFromSwitch(datapathID,
				priority,
				tableID,
				flowMatch.getNodeID());
	}

}
