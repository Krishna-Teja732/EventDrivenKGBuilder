package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.HashSet;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.ListIterator;

import org.springframework.data.util.Pair;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.api.dto.flowrule.OFPAction;
import in.ac.iith.kgbuilder.database.schema.nodes.MatchType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowAction;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

abstract class FlowRuleEvent extends Event {
	protected Long tableID;
	protected int priority;
	protected FlowRuleDTO flowRuleDTO;

	public FlowRuleEvent(Long datapathID, Long tableID, int priority, FlowRuleDTO flowRuleDTO) {
		super(datapathID);
		this.tableID = tableID;
		this.priority = priority;
		this.flowRuleDTO = flowRuleDTO;
	}

	public FlowRule mapToFlowRule(boolean debugEnabled, List<Pair<String, String>> nodeInfo) {
		HashSet<MatchType> matchTypes = new HashSet<>();
		for (String matchFieldString : flowRuleDTO.oxm_fields().keySet()) {
			MatchType matchType = new MatchType(matchFieldString,
					flowRuleDTO.oxm_fields().get(matchFieldString));
			if (debugEnabled) {
				nodeInfo.add(Pair.of(matchType.getClass().getSimpleName(), matchType.getNodeID()));
			}
			matchTypes.add(matchType);
		}

		ArrayList<HasActionType> hasActionTypes = new ArrayList<>();
		ListIterator<OFPAction> iterator = Collections.emptyListIterator();
		if (flowRuleDTO.ofpInstructions() != null) {
			iterator = flowRuleDTO.ofpInstructions().getFirst()
					.ofpInstructionActions()
					.ofpAction().listIterator();
		}
		while (iterator.hasNext()) {
			int order = iterator.nextIndex();
			ActionType actionType = new ActionType("OUTPUT",
					String.valueOf(iterator.next().ofpActionOutput().port()));
			hasActionTypes.add(new HasActionType(order, actionType));
			if (debugEnabled) {
				nodeInfo.add(Pair.of(actionType.getClass().getSimpleName(), actionType.getNodeID()));
			}
		}
		FlowMatch flowMatch = new FlowMatch(matchTypes);
		FlowAction flowAction = new FlowAction(hasActionTypes);
		FlowRule flowRule = new FlowRule(flowMatch, flowAction);

		if (debugEnabled) {
			nodeInfo.add(Pair.of(flowMatch.getClass().getSimpleName(), flowMatch.getNodeID()));
			nodeInfo.add(Pair.of(flowAction.getClass().getSimpleName(), flowAction.getNodeID()));
			nodeInfo.add(Pair.of(flowRule.getClass().getSimpleName(), flowRule.getNodeID()));
		}

		return flowRule;
	}
}
