package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.List;
import java.util.ArrayList;

import org.springframework.data.util.Pair;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.MatchType;
import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowAction;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class CreateFlowRuleEvent extends FlowRuleEvent {

	public CreateFlowRuleEvent(Long datapathID,
			Long tableID,
			int priority,
			FlowRuleDTO flowRuleDTO, ForwardingDeviceRepository deviceRepository) {
		super(datapathID, tableID, priority, flowRuleDTO, deviceRepository);
	}

	@Override
	public List<Pair<String, String>> execute() {
		List<Pair<String, String>> nodeInfo = new ArrayList<>();
		FlowRule flowRule = this.mapToFlowRule(nodeInfo);
		FlowMatch flowMatch = flowRule.getFlowMatch();
		FlowAction flowAction = flowRule.getFlowAction();

		if (!deviceRepository.flowRuleExists(flowRule.getNodeID())) {

			if (!deviceRepository.flowMatchExists(flowMatch.getNodeID())) {
				deviceRepository.createFlowMatch(flowMatch.getNodeID());

				for (MatchType matchType : flowMatch.getMatchTypes()) {
					deviceRepository.createMatchType(matchType.getMatchField(),
							matchType.getMatchValue(), matchType.getNodeID(),
							flowMatch.getNodeID());
				}
			}

			if (!deviceRepository.flowActionExists(flowAction.getNodeID())) {
				deviceRepository.createFlowAction(flowAction.getNodeID());

				for (HasActionType hasActionType : flowAction.getHasActionTypes()) {
					ActionType actionType = hasActionType.getActionType();
					int order = hasActionType.getOrder();
					deviceRepository.createActionType(actionType.getActionType(),
							actionType.getActionAttribute(),
							actionType.getNodeID(), order, flowAction.getNodeID());
				}
			}

			deviceRepository.createFlowRule(flowRule.getNodeID(),
					flowMatch.getNodeID(),
					flowAction.getNodeID());
		}

		deviceRepository.addFlowRuleToSwitch(datapathID, priority, tableID,
				flowRule.getNodeID());

		return nodeInfo;
	}

}
