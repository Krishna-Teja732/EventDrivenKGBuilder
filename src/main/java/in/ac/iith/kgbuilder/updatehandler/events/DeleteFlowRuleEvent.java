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
		FlowRule flowRule = this.mapToFlowRule();
		deviceRepository.deleteFlowRuleWithFlowID(forwardingDeviceID,
				priority,
				flowRule.getNodeID());
	}

}
