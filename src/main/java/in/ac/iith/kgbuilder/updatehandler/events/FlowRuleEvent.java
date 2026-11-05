package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.HashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.ListIterator;

import org.springframework.core.retry.RetryTemplate;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.api.dto.flowrule.OFPAction;
import in.ac.iith.kgbuilder.database.schema.nodes.MatchType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowAction;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;
import in.ac.iith.kgbuilder.utils.AsynchronousLogger;
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

abstract class FlowRuleEvent extends Event {

	protected int priority;

	protected FlowRuleDTO flowRuleDTO;

	protected String forwardingDeviceID;

	protected FlowRule flowRule;

	public FlowRuleEvent(String forwardingDeviceID,
			int priority,
			FlowRuleDTO flowRuleDTO,
			ForwardingDeviceRepository deviceRepository,
			RetryTemplate retryTemplate,
			AsynchronousLogger metricsLogger,
			AsynchronousLogger infoLogger) {

		super(deviceRepository, retryTemplate, metricsLogger, infoLogger);
		this.forwardingDeviceID = forwardingDeviceID;
		this.priority = priority;
		this.flowRuleDTO = flowRuleDTO;
	}

	@Override
	public String computeHashID() {
		HashSet<MatchType> matchTypes = new HashSet<>();
		for (String matchFieldString : flowRuleDTO.oxm_fields().keySet()) {
			MatchType matchType = new MatchType(matchFieldString,
					flowRuleDTO.oxm_fields().get(matchFieldString));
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
		}
		FlowMatch flowMatch = new FlowMatch(matchTypes);
		FlowAction flowAction = new FlowAction(hasActionTypes);

		this.flowRule = new FlowRule(flowMatch, flowAction);
		return flowRule.getNodeID();
	}
}
