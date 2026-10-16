package in.ac.iith.kgbuilder.updatehandler.events;

import java.io.IOException;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.stereotype.Component;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;
import in.ac.iith.kgbuilder.utils.AsynchronousLogger;
import jakarta.annotation.PreDestroy;

@Component
public class EventFactory {

	private final ForwardingDeviceRepository deviceRepository;;

	private final AsynchronousLogger metricsLogger;

	private final AsynchronousLogger infoLogger;

	private final RetryTemplate retryTemplate;

	public EventFactory(
			@Autowired ForwardingDeviceRepository deviceRepository,
			@Autowired @Qualifier("eventRetryTemplate") RetryTemplate retryTemplate,
			@Value("${event.debug:false}") boolean debugEnabled,
			@Value("${event.debug.output.dir:run/debug}") String outputDir) throws IOException {

		this.deviceRepository = deviceRepository;

		this.retryTemplate = retryTemplate;

		this.metricsLogger = new AsynchronousLogger(debugEnabled,
				Paths.get(outputDir, "event_metrics.csv").toAbsolutePath(),
				"TimeStamp,EventID,EventType,QueuingDelay(ns),ExecutionTime(ns),TotalTime(ns)\n",
				true);

		this.infoLogger = new AsynchronousLogger(debugEnabled,
				Paths.get(outputDir, "event_info.csv").toAbsolutePath(),
				"TimeStamp,EventID,EventType,EventPhase\n",
				true);
	}

	@PreDestroy
	public void close() throws IOException {
		this.metricsLogger.close();
		this.infoLogger.close();
	}

	public CreateForwardingDeviceEvent createForwardingDeviceEvent(String forwardingDeviceID) {
		return new CreateForwardingDeviceEvent(forwardingDeviceID, deviceRepository, retryTemplate,
				metricsLogger, infoLogger);
	}

	public DeleteForwardingDeviceEvent deleteForwardingDeviceEvent(String forwardingDeviceID) {
		return new DeleteForwardingDeviceEvent(forwardingDeviceID, deviceRepository, retryTemplate,
				metricsLogger, infoLogger);
	}

	public CreateFlowRuleEvent createFlowRuleEvent(String forwardingDeviceID, FlowRuleDTO flowRuleDTO) {
		return new CreateFlowRuleEvent(forwardingDeviceID, flowRuleDTO.priority(), flowRuleDTO,
				deviceRepository, retryTemplate, metricsLogger, infoLogger);
	}

	public DeleteFlowRuleEvent deleteFlowRuleEvent(String forwardingDeviceID, FlowRuleDTO flowRuleDTO) {
		return new DeleteFlowRuleEvent(forwardingDeviceID, flowRuleDTO.priority(), flowRuleDTO,
				deviceRepository, retryTemplate, metricsLogger, infoLogger);
	}

	public CreateLinkEvent createLinkEvent(LinkDTO linkDTO) {
		return new CreateLinkEvent(linkDTO, deviceRepository, retryTemplate, metricsLogger, infoLogger);
	}

	public DeleteLinkEvent deleteLinkEvent(LinkDTO linkDTO) {
		return new DeleteLinkEvent(linkDTO, deviceRepository, retryTemplate, metricsLogger, infoLogger);
	}

	public CreateHostEvent createHostEvent(HostDTO hostDTO) {
		return new CreateHostEvent(hostDTO, deviceRepository, retryTemplate, metricsLogger, infoLogger);
	}

}
