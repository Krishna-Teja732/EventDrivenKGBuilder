package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.util.Pair;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class DeleteFlowRuleEvent extends FlowRuleEvent {

	public DeleteFlowRuleEvent(Long datapathID,
			Long tableID,
			int priority,
			FlowRuleDTO flowRuleDTO,
			ForwardingDeviceRepository deviceRepository) {
		super(datapathID, tableID, priority, flowRuleDTO, deviceRepository);
	}

	@Override
	public List<Pair<String, String>> execute() {
		FlowRule flowRule = this.mapToFlowRule(new ArrayList<>());
		FlowMatch flowMatch = flowRule.getFlowMatch();
		deviceRepository.deleteFlowRuleFromSwitch(datapathID,
				priority,
				tableID,
				flowMatch.getNodeID());
		return List.of();
	}

}
