package in.ac.iith.kgbuilder.updatehandler.events;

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
			FlowRuleDTO flowRuleDTO) {
		super(datapathID, tableID, priority, flowRuleDTO);
	}

	@Override
	public void run(ForwardingDeviceRepository switchRepository, boolean debugEnabled,
			List<Pair<String, String>> debugInfo) {
		FlowRule flowRule = this.mapToFlowRule(debugEnabled, debugInfo);
		FlowMatch flowMatch = flowRule.getFlowMatch();
		switchRepository.deleteFlowRuleFromSwitch(datapathID,
				priority,
				tableID,
				flowMatch.getNodeID());
	}

}
