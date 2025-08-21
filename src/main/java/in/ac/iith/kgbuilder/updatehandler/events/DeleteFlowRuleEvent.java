package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import lombok.AllArgsConstructor;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.nodes.MatchType;
import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowAction;
import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;

@AllArgsConstructor
public class DeleteFlowRuleEvent implements Event {
	private Long datapathID;
	private Long tableID;
	private int priority;
	private FlowMatch flowMatch;
	private OpenFlowSwitchRepository switchOperations;

	@Override
	public void execute() {
		this.switchOperations.deleteFlowRuleFromSwitch(datapathID,
				priority,
				tableID,
				flowMatch.getNodeID());
	}

}
