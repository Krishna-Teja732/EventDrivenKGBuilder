package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class DeleteFlowRuleEvent extends FlowRuleEvent {

	public DeleteFlowRuleEvent(String forwardingDeviceID,
			int priority,
			FlowRuleDTO flowRuleDTO,
			ForwardingDeviceRepository deviceRepository) {
		super(forwardingDeviceID, priority, flowRuleDTO, deviceRepository);
	}

	@Override
	public Void execute() {
		String eth_src = "", eth_dst = "", in_port = "";
		FlowRule flowRule = this.mapToFlowRule();

		for (var mt : flowRule.getFlowMatch().getMatchTypes()) {
			switch (mt.getMatchField()) {
				case "eth_src" -> eth_src = mt.getMatchValue();
				case "eth_dst" -> eth_dst = mt.getMatchValue();
				case "in_port" -> in_port = mt.getMatchValue();
			}
		}

		if (!eth_src.equals("")) {
			deviceRepository.deleteFlowRuleSrcDst(forwardingDeviceID, priority, eth_dst, eth_src);
		} else if (!in_port.equals("")) {
			deviceRepository.deleteFlowRuleDstInp(forwardingDeviceID, priority, eth_dst, in_port);
		} else {
			deviceRepository.deleteFlowRuleDst(forwardingDeviceID, priority, eth_dst);
		}

		return null;
	}

}
