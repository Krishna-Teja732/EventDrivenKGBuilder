package in.ac.iith.kgbuilder.events;

import org.springframework.core.retry.RetryTemplate;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.database.GraphQueryHelper;
import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;

public class DeleteFlowRuleEvent extends FlowRuleEvent {

	public DeleteFlowRuleEvent(String forwardingDeviceID,
			FlowRuleDTO flowRuleDTO,
			GraphQueryHelper graphQueryHelper,
			RetryTemplate retryTemplate,
			boolean debugEnabled,
			AsynchronousFileWriter eventMetricsWriter,
			AsynchronousFileWriter eventInfoWriter) {
		super(forwardingDeviceID, flowRuleDTO, graphQueryHelper, retryTemplate, debugEnabled,
				eventMetricsWriter, eventInfoWriter);
	}

	@Override
	public Void execute() {
		graphQueryHelper.deleteFlowRuleUsingFlowRuleID(nodeIDs);
		return null;
	}

}
