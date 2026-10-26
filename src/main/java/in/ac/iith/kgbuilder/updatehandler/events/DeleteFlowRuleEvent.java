package in.ac.iith.kgbuilder.updatehandler.events;

import org.springframework.core.retry.RetryTemplate;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.utils.AsynchronousLogger;
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class DeleteFlowRuleEvent extends FlowRuleEvent {

	public DeleteFlowRuleEvent(String forwardingDeviceID,
			int priority,
			FlowRuleDTO flowRuleDTO,
			ForwardingDeviceRepository deviceRepository,
			RetryTemplate retryTemplate,
			AsynchronousLogger metricsLogger,
			AsynchronousLogger infoLogger) {
		super(forwardingDeviceID, priority, flowRuleDTO, deviceRepository, retryTemplate, metricsLogger,
				infoLogger);
	}

	@Override
	public void doWork() {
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

	}

}
