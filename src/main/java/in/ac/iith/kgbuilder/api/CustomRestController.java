package in.ac.iith.kgbuilder.api;

import java.time.Instant;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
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
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;
import in.ac.iith.kgbuilder.updatehandler.EventExecutionHandler;
import in.ac.iith.kgbuilder.updatehandler.EventScheduler;
import in.ac.iith.kgbuilder.updatehandler.events.*;
import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;

@RestController
@RequestMapping("/openflow13")
public class CustomRestController {

	@Autowired
	private EventScheduler eventScheduler;

	@Autowired
	private EventExecutionHandler eventExecutionHandler;

	@Autowired
	private ForwardingDeviceRepository deviceRepository;

	@Autowired
	@Qualifier("eventInfoFile")
	private AsynchronousFileWriter eventInfoFile;

	@Value("${event.debug:false}")
	private boolean debugEnabled;

	private final Logger logger = LogManager.getLogger(this.getClass());

	@PostMapping("/{forwardingDeviceID}")
	private ResponseEntity createForwardingDevice(@PathVariable String forwardingDeviceID) {
		Event event = new CreateForwardingDeviceEvent(forwardingDeviceID, deviceRepository);
		eventExecutionHandler.createNewThread();
		return pushEventHelper(event, forwardingDeviceID);
	}

	@DeleteMapping("/{forwardingDeviceID}")
	private ResponseEntity deleteForwardingDeviceEvent(@PathVariable String forwardingDeviceID) {
		Event event = new DeleteForwardingDeviceEvent(forwardingDeviceID, deviceRepository);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@PostMapping("/{forwardingDeviceID}/flowrule")
	private ResponseEntity createFlowRule(
			@PathVariable String forwardingDeviceID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = new CreateFlowRuleEvent(forwardingDeviceID, flowRuleDTO.priority(), flowRuleDTO,
				deviceRepository);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@DeleteMapping("/{forwardingDeviceID}/flowrule")
	private ResponseEntity deleteFlowRule(
			@PathVariable String forwardingDeviceID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = new DeleteFlowRuleEvent(forwardingDeviceID, flowRuleDTO.priority(), flowRuleDTO,
				deviceRepository);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@PostMapping("/links")
	private ResponseEntity createLink(@RequestBody LinkDTO linkDTO) {
		Event event = new CreateLinkEvent(linkDTO, deviceRepository);
		return pushEventHelper(event, linkDTO.src_port().forwardingDeviceID());
	}

	@DeleteMapping("/links")
	private ResponseEntity deleteLink(@RequestBody LinkDTO linkDTO) {
		Event event = new DeleteLinkEvent(linkDTO, deviceRepository);
		return pushEventHelper(event, linkDTO.src_port().forwardingDeviceID());
	}

	@PostMapping("/hosts")
	private ResponseEntity createHost(@RequestBody HostDTO hostDTO) {
		Event event = new CreateHostEvent(hostDTO, deviceRepository);
		return pushEventHelper(event, hostDTO.port().forwardingDeviceID());
	}

	private ResponseEntity pushEventHelper(Event event, String forwardingDeviceID) {
		eventScheduler.pushEvent(forwardingDeviceID, event);
		if (debugEnabled) {
			eventInfoFile.write(String.format("%s,%s,%s,%s\n", Instant.now(), event.getEventID(),
					event.getClass().getSimpleName(), "Queued"));
		}
		return ResponseEntity.ok().build();
	}
}
