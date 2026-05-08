package in.ac.iith.kgbuilder.api;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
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
import in.ac.iith.kgbuilder.updatehandler.EventExecutionHandler;
import in.ac.iith.kgbuilder.updatehandler.EventScheduler;
import in.ac.iith.kgbuilder.updatehandler.events.*;
import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;

import in.ac.iith.kgbuilder.database.schema.nodes.*;

@RestController
@RequestMapping("/openflow13")
public class CustomRestController {

	@Autowired
	private EventScheduler eventScheduler;

	@Autowired
	private EventExecutionHandler eventExecutionHandler;

	@Autowired
	private GraphQueryHelper graphQueryHelper;

	@Autowired
	@Qualifier("eventInfoFile")
	private AsynchronousFileWriter eventInfoFile;

	@Value("${event.debug:false}")
	private boolean debugEnabled;

	private Logger logger = LoggerFactory.getLogger(this.getClass());

	@PostMapping("/{forwardingDeviceID}")
	private ResponseEntity createForwardingDevice(@PathVariable String forwardingDeviceID) {
		Event event = new CreateForwardingDeviceEvent(forwardingDeviceID, graphQueryHelper);
		eventScheduler.createEventQueue(forwardingDeviceID);
		eventExecutionHandler.createNewThread();
		return pushEventHelper(event, forwardingDeviceID);
	}

	@DeleteMapping("/{forwardingDeviceID}")
	private ResponseEntity deleteForwardingDeivce(@PathVariable String forwardingDeviceID) {
		Event event = new DeleteForwardingDeviceEvent(forwardingDeviceID, graphQueryHelper);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@PostMapping("/{forwardingDeviceID}/flowrule")
	private ResponseEntity createFlowRule(
			@PathVariable String forwardingDeviceID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = new CreateFlowRuleEvent(forwardingDeviceID, flowRuleDTO, graphQueryHelper);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@DeleteMapping("/{forwardingDeviceID}/flowrule")
	private ResponseEntity deleteFlowRule(
			@PathVariable String forwardingDeviceID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = new DeleteFlowRuleEvent(forwardingDeviceID, flowRuleDTO, graphQueryHelper);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@PostMapping("/links")
	private ResponseEntity createLink(@RequestBody LinkDTO linkDTO) {
		Event event = new CreateLinkEvent(linkDTO, graphQueryHelper);
		return pushEventHelper(event, linkDTO.src_port().forwardingDeviceID());
	}

	@DeleteMapping("/links")
	private ResponseEntity deleteLink(@RequestBody LinkDTO linkDTO) {
		Event event = new DeleteLinkEvent(linkDTO, graphQueryHelper);
		return pushEventHelper(event, linkDTO.src_port().forwardingDeviceID());
	}

	@PostMapping("/hosts")
	private ResponseEntity createHost(@RequestBody HostDTO hostDTO) {
		Event event = new CreateHostEvent(hostDTO, graphQueryHelper);
		return pushEventHelper(event, hostDTO.port().forwardingDeviceID());
	}

	private ResponseEntity pushEventHelper(Event event, String forwardingDeivceID) {
		try {
			eventScheduler.pushEventAsync(forwardingDeivceID, event);
		} catch (NullPointerException exception) {
			this.logger.warn("Event queue does not exist", exception);
			return ResponseEntity.badRequest()
					.body(String.format("ForwardingDevice with ID {} not created",
							forwardingDeivceID));
		}
		if (debugEnabled) {
			eventInfoFile.write(String.format("%s,%s,%s,%s\n", Instant.now(), event.getEventID(),
					event.getClass().getSimpleName(), "Queued"));
		}
		return ResponseEntity.ok().build();
	}
}
