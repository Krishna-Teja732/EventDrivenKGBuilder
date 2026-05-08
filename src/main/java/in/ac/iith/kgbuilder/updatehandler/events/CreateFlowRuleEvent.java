package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.database.GraphQueryHelper;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.MatchType;
import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowAction;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;
import in.ac.iith.kgbuilder.database.schema.relations.HasFlowRule;

public class CreateFlowRuleEvent extends FlowRuleEvent {

	public CreateFlowRuleEvent(String forwardingDeviceID, FlowRuleDTO flowRuleDTO,
			GraphQueryHelper graphQueryHelper) {
		super(forwardingDeviceID, flowRuleDTO, graphQueryHelper);
	}

	@Override
	public void run() {
		HasFlowRule hasFlowRule = this.mapToFlowRule();
		FlowRule flowRule = hasFlowRule.flowRule();
		FlowMatch flowMatch = flowRule.flowMatch();
		FlowAction flowAction = flowRule.flowAction();

		if (graphQueryHelper.createGraphNode(flowRule)) {

			if (graphQueryHelper.createGraphNode(flowMatch)) {
				for (MatchType matchType : flowMatch.getMatchTypes()) {
					graphQueryHelper.createMatchType(matchType, flowMatch);
				}
			}

			if (graphQueryHelper.createGraphNode(flowAction)) {
				for (HasActionType hasActionType : flowAction.getHasActionTypes()) {
					ActionType actionType = hasActionType.actionType();
					int order = hasActionType.order();
					graphQueryHelper.createActionType(actionType, order, flowAction);
				}
			}

			graphQueryHelper.createFlowRule(flowRule, flowMatch, flowAction);
		}

		graphQueryHelper.addFlowRuleToForwardingDevice(hasFlowRule);
	}

}
