package in.ac.iith.kgbuilder.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.beans.factory.annotation.Autowired;

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

import in.ac.iith.kgbuilder.updatehandler.events.CreateFlowRuleEvent;
import in.ac.iith.kgbuilder.updatehandler.events.CreateHostEvent;
import in.ac.iith.kgbuilder.updatehandler.events.CreateLinkEvent;
import in.ac.iith.kgbuilder.updatehandler.events.CreateSwitchEvent;
import in.ac.iith.kgbuilder.updatehandler.events.DeleteFlowRuleEvent;
import in.ac.iith.kgbuilder.updatehandler.events.DeleteSwitchEvent;
import in.ac.iith.kgbuilder.updatehandler.events.DeleteLinkEvent;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;

@RestController
@RequestMapping("/ryu/openflow13")
public class CustomRestController {

	@Autowired
	private OpenFlowSwitchRepository switchOperations;

	@PostMapping("/{datapathID}")
	private ResponseEntity createSwitch(@PathVariable Long datapathID) {
		new CreateSwitchEvent(datapathID, switchOperations).execute();
		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{datapathID}")
	private ResponseEntity deleteSwitch(@PathVariable Long datapathID) {
		new DeleteSwitchEvent(datapathID, switchOperations).execute();
		return ResponseEntity.ok().build();
	}

	@PostMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity createFlowRule(@PathVariable Long datapathID, @PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {

		CreateFlowRuleEvent event = CreateFlowRuleEvent.builder()
				.datapathID(datapathID)
				.tableID(tableID)
				.priority(flowRuleDTO.priority())
				.flowRuleDTO(flowRuleDTO)
				.switchOperations(switchOperations).build();

		event.execute();

		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity deleteFlowRule(@PathVariable Long datapathID, @PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {

		DeleteFlowRuleEvent event = DeleteFlowRuleEvent.builder()
				.datapathID(datapathID)
				.tableID(tableID)
				.priority(flowRuleDTO.priority())
				.flowRuleDTO(flowRuleDTO)
				.switchOperations(switchOperations)
				.build();

		event.execute();

		return ResponseEntity.ok().build();
	}

	@PostMapping("/links")
	private ResponseEntity createLink(@RequestBody LinkDTO linkDTO) {
		new CreateLinkEvent(linkDTO, this.switchOperations).execute();
		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/links")
	private ResponseEntity deleteLink(@RequestBody LinkDTO linkDTO) {
		new DeleteLinkEvent(linkDTO, this.switchOperations).execute();
		return ResponseEntity.ok().build();
	}

	@PostMapping("/hosts")
	private ResponseEntity createHost(@RequestBody HostDTO hostDTO) {
		new CreateHostEvent(hostDTO, this.switchOperations).execute();
		return ResponseEntity.ok().build();
	}

}
