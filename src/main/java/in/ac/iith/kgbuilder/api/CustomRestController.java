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

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;
import in.ac.iith.kgbuilder.updatehandler.EventScheduler;
import in.ac.iith.kgbuilder.updatehandler.events.*;
import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;

@RestController
@RequestMapping("/ryu/openflow13")
public class CustomRestController {

	@Autowired
	private OpenFlowSwitchRepository switchOperations;

	@Autowired
	private EventScheduler eventScheduler;

	private Logger logger = LoggerFactory.getLogger(this.getClass());

	@PostMapping("/{datapathID}")
	private ResponseEntity createSwitch(@PathVariable Long datapathID) {
		Event event = new CreateSwitchEvent(datapathID, switchOperations);
		try {
			eventScheduler.createEventQueue(datapathID);
		} catch (InterruptedException exception) {
			logger.warn("Creating event queue for switch was interrupted", exception);
			return ResponseEntity.internalServerError().build();
		}
		return pushEventHelper(datapathID, event);
	}

	@DeleteMapping("/{datapathID}")
	private ResponseEntity deleteSwitch(@PathVariable Long datapathID) {
		Event event = new DeleteSwitchEvent(datapathID, switchOperations);
		return pushEventHelper(datapathID, event);
	}

	@PostMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity createFlowRule(
			@PathVariable Long datapathID,
			@PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = CreateFlowRuleEvent.builder()
				.datapathID(datapathID)
				.tableID(tableID)
				.priority(flowRuleDTO.priority())
				.flowRuleDTO(flowRuleDTO)
				.switchOperations(switchOperations).build();
		return pushEventHelper(datapathID, event);
	}

	@DeleteMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity deleteFlowRule(
			@PathVariable Long datapathID,
			@PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = DeleteFlowRuleEvent.builder()
				.datapathID(datapathID)
				.tableID(tableID)
				.priority(flowRuleDTO.priority())
				.flowRuleDTO(flowRuleDTO)
				.switchOperations(switchOperations)
				.build();
		return pushEventHelper(datapathID, event);
	}

	@PostMapping("/links")
	private ResponseEntity createLink(@RequestBody LinkDTO linkDTO) {
		Event event = new CreateLinkEvent(linkDTO, switchOperations);
		return pushEventHelper(linkDTO.src_port().datapathID(), event);
	}

	@DeleteMapping("/links")
	private ResponseEntity deleteLink(@RequestBody LinkDTO linkDTO) {
		Event event = new DeleteLinkEvent(linkDTO, switchOperations);
		return pushEventHelper(linkDTO.src_port().datapathID(), event);
	}

	@PostMapping("/hosts")
	private ResponseEntity createHost(@RequestBody HostDTO hostDTO) {
		Event event = new CreateHostEvent(hostDTO, switchOperations);
		return pushEventHelper(hostDTO.port().datapathID(), event);
	}

	private ResponseEntity pushEventHelper(Long datapathID, Event event) {
		try {
			eventScheduler.pushEvent(datapathID, event);
		} catch (InterruptedException exception) {
			this.logger.error("Adding {} to queue interrupted",
					event.getClass().getSimpleName(),
					exception);
			return ResponseEntity.internalServerError().build();
		} catch (NullPointerException exception) {
			this.logger.warn("Event queue does not exist", exception);
			return ResponseEntity.badRequest()
					.body(String.format("Switch with DPID {} not created", datapathID));
		}
		return ResponseEntity.ok().build();
	}
}
