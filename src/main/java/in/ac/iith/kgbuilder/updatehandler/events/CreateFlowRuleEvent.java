package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.MatchType;
import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowAction;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;

import lombok.experimental.SuperBuilder;

@SuperBuilder
public class CreateFlowRuleEvent extends FlowRuleEvent {

	@Override
	public void execute() {
		FlowRule flowRule = this.mapDTOtoFlowRule();
		FlowMatch flowMatch = flowRule.getFlowMatch();
		FlowAction flowAction = flowRule.getFlowAction();

		if (!this.switchOperations.flowRuleExists(flowRule.getNodeID())) {

			if (!this.switchOperations.flowMatchExists(flowMatch.getNodeID())) {
				this.switchOperations.createFlowMatch(flowMatch.getNodeID());

				for (MatchType matchType : flowMatch.getMatchTypes()) {
					this.switchOperations.createMatchType(matchType.getMatchField(),
							matchType.getMatchValue(), matchType.getNodeID(),
							flowMatch.getNodeID());
				}
			}

			if (!this.switchOperations.flowActionExists(flowAction.getNodeID())) {
				this.switchOperations.createFlowAction(flowAction.getNodeID());

				for (HasActionType hasActionType : flowAction.getHasActionTypes()) {
					ActionType actionType = hasActionType.getActionType();
					int order = hasActionType.getOrder();
					this.switchOperations.createActionType(actionType.getActionType(),
							actionType.getActionAttribute(),
							actionType.getNodeID(), order, flowAction.getNodeID());
				}
			}

			this.switchOperations.createFlowRule(flowRule.getNodeID(),
					flowMatch.getNodeID(),
					flowAction.getNodeID());
		}

		this.switchOperations.addFlowRuleToSwitch(datapathID, priority, tableID,
				flowRule.getNodeID());
	}

}
