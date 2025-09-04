package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.MatchType;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowAction;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;

import org.springframework.data.repository.Repository;
import org.springframework.beans.TypeMismatchException;
import lombok.experimental.SuperBuilder;

@SuperBuilder
public class CreateFlowRuleEvent extends FlowRuleEvent {

	@Override
	public void execute(Repository repository) {
		if (!(repository instanceof OpenFlowSwitchRepository)) {
			throw new TypeMismatchException(repository, OpenFlowSwitchRepository.class);
		}
		OpenFlowSwitchRepository switchRepository = (OpenFlowSwitchRepository) repository;

		FlowRule flowRule = this.mapDTOtoFlowRule();
		FlowMatch flowMatch = flowRule.getFlowMatch();
		FlowAction flowAction = flowRule.getFlowAction();

		if (!switchRepository.flowRuleExists(flowRule.getNodeID())) {

			if (!switchRepository.flowMatchExists(flowMatch.getNodeID())) {
				switchRepository.createFlowMatch(flowMatch.getNodeID());

				for (MatchType matchType : flowMatch.getMatchTypes()) {
					switchRepository.createMatchType(matchType.getMatchField(),
							matchType.getMatchValue(), matchType.getNodeID(),
							flowMatch.getNodeID());
				}
			}

			if (!switchRepository.flowActionExists(flowAction.getNodeID())) {
				switchRepository.createFlowAction(flowAction.getNodeID());

				for (HasActionType hasActionType : flowAction.getHasActionTypes()) {
					ActionType actionType = hasActionType.getActionType();
					int order = hasActionType.getOrder();
					switchRepository.createActionType(actionType.getActionType(),
							actionType.getActionAttribute(),
							actionType.getNodeID(), order, flowAction.getNodeID());
				}
			}

			switchRepository.createFlowRule(flowRule.getNodeID(),
					flowMatch.getNodeID(),
					flowAction.getNodeID());
		}

		switchRepository.addFlowRuleToSwitch(datapathID, priority, tableID,
				flowRule.getNodeID());
	}

}
