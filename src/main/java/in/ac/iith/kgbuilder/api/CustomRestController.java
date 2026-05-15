package in.ac.iith.kgbuilder.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Semaphore;

import org.jctools.maps.NonBlockingHashMap;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.database.GraphQueryHelper;
import in.ac.iith.kgbuilder.events.*;
import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;
import in.ac.iith.kgbuilder.utils.EventExecutionHandler;

@RestController
@RequestMapping("/openflow13")
public class CustomRestController {

	@Autowired
	private GraphQueryHelper graphQueryHelper;

	@Autowired
	private RetryTemplate retryTemplate;

	@Value("${event.debug:false}")
	private boolean debugEnabled;

	@Autowired
	@Qualifier("eventInfoFile")
	private AsynchronousFileWriter eventInfoWriter;

	@Autowired
	@Qualifier("eventMetricsFile")
	private AsynchronousFileWriter eventMetricsWriter;

	@Autowired
	@Qualifier("maxConcurrentEvents")
	private Semaphore maxConecurrentEvents;

	private final Logger logger = LoggerFactory.getLogger(this.getClass());

	private final NonBlockingHashMap<String, EventExecutionHandler> eventHandlers = new NonBlockingHashMap<>();

	@PostMapping("/{forwardingDeviceID}")
	private ResponseEntity createForwardingDevice(@PathVariable String forwardingDeviceID) {
		Event event = new CreateForwardingDeviceEvent(forwardingDeviceID,
				graphQueryHelper,
				retryTemplate,
				debugEnabled,
				eventMetricsWriter,
				eventInfoWriter);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@DeleteMapping("/{forwardingDeviceID}")
	private ResponseEntity deleteForwardingDeivce(@PathVariable String forwardingDeviceID) {
		Event event = new DeleteForwardingDeviceEvent(forwardingDeviceID,
				graphQueryHelper,
				retryTemplate,
				debugEnabled,
				eventMetricsWriter,
				eventInfoWriter);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@PostMapping("/{forwardingDeviceID}/flowrule")
	private ResponseEntity createFlowRule(
			@PathVariable String forwardingDeviceID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = new CreateFlowRuleEvent(forwardingDeviceID,
				flowRuleDTO,
				graphQueryHelper,
				retryTemplate,
				debugEnabled,
				eventMetricsWriter,
				eventInfoWriter);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@DeleteMapping("/{forwardingDeviceID}/flowrule")
	private ResponseEntity deleteFlowRule(
			@PathVariable String forwardingDeviceID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = new DeleteFlowRuleEvent(forwardingDeviceID,
				flowRuleDTO,
				graphQueryHelper,
				retryTemplate,
				debugEnabled,
				eventMetricsWriter,
				eventInfoWriter);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@PostMapping("/links")
	private ResponseEntity createLink(@RequestBody LinkDTO linkDTO) {
		Event event = new CreateLinkEvent(linkDTO,
				graphQueryHelper,
				retryTemplate,
				debugEnabled,
				eventMetricsWriter,
				eventInfoWriter);
		return pushEventHelper(event, linkDTO.src_port().forwardingDeviceID());
	}

	@DeleteMapping("/links")
	private ResponseEntity deleteLink(@RequestBody LinkDTO linkDTO) {
		Event event = new DeleteLinkEvent(linkDTO,
				graphQueryHelper,
				retryTemplate,
				debugEnabled,
				eventMetricsWriter,
				eventInfoWriter);
		return pushEventHelper(event, linkDTO.src_port().forwardingDeviceID());
	}

	@PostMapping("/hosts")
	private ResponseEntity createHost(@RequestBody HostDTO hostDTO) {
		Event event = new CreateHostEvent(hostDTO,
				graphQueryHelper,
				retryTemplate,
				debugEnabled,
				eventMetricsWriter,
				eventInfoWriter);
		return pushEventHelper(event, hostDTO.port().forwardingDeviceID());
	}

	private ResponseEntity pushEventHelper(Event event, String forwardingDeviceID) {
		var eventHandler = eventHandlers.computeIfAbsent(forwardingDeviceID,
				(key) -> new EventExecutionHandler(key, maxConecurrentEvents));
		eventHandler.pushEvent(event);
		return ResponseEntity.ok().build();
	}
}
