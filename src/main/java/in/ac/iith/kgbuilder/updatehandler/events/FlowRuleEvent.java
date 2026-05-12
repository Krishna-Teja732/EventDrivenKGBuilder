package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.HashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.ListIterator;
import java.util.Map;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.api.dto.flowrule.OFPAction;
import in.ac.iith.kgbuilder.database.schema.nodes.MatchType;
import in.ac.iith.kgbuilder.database.schema.relations.HasFlowRule;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowAction;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.nodes.ForwardingDevice;
import in.ac.iith.kgbuilder.database.GraphQueryHelper;

abstract class FlowRuleEvent extends Event {

	protected FlowRuleDTO flowRuleDTO;

	protected ForwardingDevice forwardingDevice;

	public FlowRuleEvent(String forwardingDeviceID,
			FlowRuleDTO flowRuleDTO,
			GraphQueryHelper graphQueryHelper) {
		super(graphQueryHelper);
		this.flowRuleDTO = flowRuleDTO;
		this.forwardingDevice = new ForwardingDevice(forwardingDeviceID);
	}

	public Map<String, Object> mapToFlowRule() {
		ArrayList<Map<String, Object>> matchTypes = new ArrayList<>();
		for (String matchFieldString : flowRuleDTO.oxm_fields().keySet()) {
			String nodeID = MatchType.buildNodeID(matchFieldString,
					flowRuleDTO.oxm_fields().get(matchFieldString));
			matchTypes.add(Map.of("matchField", matchFieldString,
					"matchValue", flowRuleDTO.oxm_fields().get(matchFieldString),
					"nodeID", nodeID));
		}
		String flowMatchID = FlowMatch.buildNodeID(matchTypes);

		ArrayList<Map<String, Object>> actionTypes = new ArrayList<>();
		ListIterator<OFPAction> iterator = Collections.emptyListIterator();
		if (flowRuleDTO.ofpInstructions() != null) {
			iterator = flowRuleDTO.ofpInstructions().getFirst()
					.ofpInstructionActions()
					.ofpAction().listIterator();
		}
		while (iterator.hasNext()) {
			int order = iterator.nextIndex();
			String type = "OUTPUT";
			String attrib = String.valueOf(iterator.next().ofpActionOutput().port());
			String nodeID = ActionType.buildNodeID(type, attrib);
			actionTypes.add(Map.of("actionType", type,
					"actionAttribute", attrib,
					"nodeID", nodeID,
					"order", order));
		}
		String flowActionID = FlowAction.buildNodeID(actionTypes);
		int flowRulePriority = flowRuleDTO.priority();
		String flowRuleID = FlowRule.buildNodeID(flowMatchID, flowActionID);
		String hasFlowRuleID = HasFlowRule.buildRelationID(flowRuleID, forwardingDevice.nodeID());

		return Map.of("ForwardingDeviceNodeID", forwardingDevice.nodeID(),
				"HasFlowRuleRelationID", hasFlowRuleID,
				"FlowRulePriority", flowRulePriority,
				"FlowRuleNodeID", flowRuleID,
				"FlowMatchNodeID", flowMatchID,
				"FlowActionNodeID", flowActionID,
				"MatchType", matchTypes,
				"ActionType", actionTypes);
	}
}
