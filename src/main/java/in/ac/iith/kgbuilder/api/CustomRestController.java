package in.ac.iith.kgbuilder.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.beans.factory.annotation.Autowired;

import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;
import in.ac.iith.kgbuilder.updatehandler.EventScheduler;
import in.ac.iith.kgbuilder.updatehandler.events.*;

@RestController
@RequestMapping("/ryu/openflow13")
public class CustomRestController {

	@Autowired
	private EventScheduler eventScheduler;

	private Logger logger = LoggerFactory.getLogger(this.getClass());

	@PostMapping("/{datapathID}")
	private ResponseEntity createSwitch(@PathVariable Long datapathID) {
		Event event = new CreateSwitchEvent(datapathID);
		try {
			eventScheduler.createEventQueue(datapathID, event);
		} catch (InterruptedException exception) {
			logger.warn("Creating event queue for switch was interrupted", exception);
			return ResponseEntity.internalServerError().build();
		}
		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{datapathID}")
	private ResponseEntity deleteSwitch(@PathVariable Long datapathID) {
		Event event = new DeleteSwitchEvent(datapathID);
		return pushEventHelper(event);
	}

	@PostMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity createFlowRule(
			@PathVariable Long datapathID,
			@PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = new CreateFlowRuleEvent(datapathID, tableID, flowRuleDTO.priority(), flowRuleDTO);
		return pushEventHelper(event);
	}

	@DeleteMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity deleteFlowRule(
			@PathVariable Long datapathID,
			@PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = new DeleteFlowRuleEvent(datapathID, tableID, flowRuleDTO.priority(), flowRuleDTO);
		return pushEventHelper(event);
	}

	@PostMapping("/links")
	private ResponseEntity createLink(@RequestBody LinkDTO linkDTO) {
		Event event = new CreateLinkEvent(linkDTO.src_port().datapathID(), linkDTO);
		return pushEventHelper(event);
	}

	@DeleteMapping("/links")
	private ResponseEntity deleteLink(@RequestBody LinkDTO linkDTO) {
		Event event = new DeleteLinkEvent(linkDTO.src_port().datapathID(), linkDTO);
		return pushEventHelper(event);
	}

	@PostMapping("/hosts")
	private ResponseEntity createHost(@RequestBody HostDTO hostDTO) {
		Event event = new CreateHostEvent(hostDTO.port().datapathID(), hostDTO);
		return pushEventHelper(event);
	}

	private ResponseEntity pushEventHelper(Event event) {
		try {
			eventScheduler.pushEvent(event.getDatapathID(), event);
			logger.debug("{} created ID:{} ", event.getClass().getSimpleName(), event.getEventID());
		} catch (InterruptedException exception) {
			this.logger.error("Adding {} to queue interrupted",
					event.getClass().getSimpleName(),
					exception);
			return ResponseEntity.internalServerError().build();
		} catch (NullPointerException exception) {
			this.logger.warn("Event queue does not exist", exception);
			return ResponseEntity.badRequest()
					.body(String.format("Switch with DPID {} not created", event.getDatapathID()));
		}
		return ResponseEntity.ok().build();
	}
}
