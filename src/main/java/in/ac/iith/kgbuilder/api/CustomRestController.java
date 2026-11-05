package in.ac.iith.kgbuilder.api;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.updatehandler.EventRouter;
import in.ac.iith.kgbuilder.updatehandler.events.Event;
import in.ac.iith.kgbuilder.updatehandler.events.EventFactory;

@RestController
@RequestMapping("/openflow13")
public class CustomRestController {

	@Autowired
	private EventRouter eventRouter;

	@Autowired
	private EventFactory eventFactory;

	private Logger logger = LogManager.getLogger(CustomRestController.class);

	@PostMapping("/{forwardingDeviceID}")
	private ResponseEntity createForwardingDevice(@PathVariable String forwardingDeviceID) {
		Event event = eventFactory.createForwardingDeviceEvent(forwardingDeviceID);
		eventRouter.createEventPipeline(forwardingDeviceID);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@DeleteMapping("/{forwardingDeviceID}")
	private ResponseEntity deleteForwardingDeviceEvent(@PathVariable String forwardingDeviceID) {
		Event event = eventFactory.deleteForwardingDeviceEvent(forwardingDeviceID);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@PostMapping("/{forwardingDeviceID}/flowrule")
	private ResponseEntity createFlowRule(
			@PathVariable String forwardingDeviceID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = eventFactory.createFlowRuleEvent(forwardingDeviceID, flowRuleDTO);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@DeleteMapping("/{forwardingDeviceID}/flowrule")
	private ResponseEntity deleteFlowRule(
			@PathVariable String forwardingDeviceID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = eventFactory.deleteFlowRuleEvent(forwardingDeviceID, flowRuleDTO);
		return pushEventHelper(event, forwardingDeviceID);
	}

	@PostMapping("/links")
	private ResponseEntity createLink(@RequestBody LinkDTO linkDTO) {
		Event event = eventFactory.createLinkEvent(linkDTO);
		return pushEventHelper(event, linkDTO.src_port().forwardingDeviceID());
	}

	@DeleteMapping("/links")
	private ResponseEntity deleteLink(@RequestBody LinkDTO linkDTO) {
		Event event = eventFactory.deleteLinkEvent(linkDTO);
		return pushEventHelper(event, linkDTO.src_port().forwardingDeviceID());
	}

	@PostMapping("/hosts")
	private ResponseEntity createHost(@RequestBody HostDTO hostDTO) {
		Event event = eventFactory.createHostEvent(hostDTO);
		return pushEventHelper(event, hostDTO.port().forwardingDeviceID());
	}

	private ResponseEntity pushEventHelper(Event event, String forwardingDeviceID) {
		if (!eventRouter.pushEvent(event, forwardingDeviceID)) {
			this.logger.warn("Event queues are full, events are dropped");
			// Too many requests, throttle sender
			return ResponseEntity.status(429).build();
		}

		return ResponseEntity.ok().build();
	}
}
