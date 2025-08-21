package in.ac.iith.kgbuilder.api;

import java.util.HashSet;
import java.util.ListIterator;
import java.util.ArrayList;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.beans.factory.annotation.Autowired;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.nodes.MatchType;
import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowAction;
import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

import in.ac.iith.kgbuilder.updatehandler.events.CreateFlowRuleEvent;
import in.ac.iith.kgbuilder.updatehandler.events.CreateHostEvent;
import in.ac.iith.kgbuilder.updatehandler.events.CreateLinkEvent;
import in.ac.iith.kgbuilder.updatehandler.events.CreateSwitchEvent;
import in.ac.iith.kgbuilder.updatehandler.events.DeleteFlowRuleEvent;
import in.ac.iith.kgbuilder.updatehandler.events.DeleteSwitchEvent;
import in.ac.iith.kgbuilder.updatehandler.events.DeleteLinkEvent;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.api.dto.flowrule.OFPAction;
import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.api.dto.link.PortDTO;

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

		HashSet<MatchType> matchTypes = new HashSet<>();
		for (String matchFieldString : flowRuleDTO.oxm_fields().keySet()) {
			MatchType matchType = new MatchType(matchFieldString,
					flowRuleDTO.oxm_fields().get(matchFieldString));
			matchTypes.add(matchType);
		}

		ArrayList<HasActionType> hasActionTypes = new ArrayList<>();
		ListIterator<OFPAction> iterator = flowRuleDTO.ofpInstructions().getFirst()
				.ofpInstructionActions()
				.ofpAction().listIterator();
		while (iterator.hasNext()) {
			int order = iterator.nextIndex();
			ActionType actionType = new ActionType("OUTPUT",
					String.valueOf(iterator.next().ofpActionOutput().port()));
			hasActionTypes.add(new HasActionType(order, actionType));
		}
		FlowMatch flowMatch = new FlowMatch(matchTypes);
		FlowAction flowAction = new FlowAction(hasActionTypes);
		FlowRule flowRule = new FlowRule(flowMatch, flowAction);

		new CreateFlowRuleEvent(datapathID,
				tableID,
				flowRuleDTO.priority(),
				flowRule,
				this.switchOperations).execute();

		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity deleteFlowRule(@PathVariable Long datapathID, @PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {

		HashSet<MatchType> matchTypes = new HashSet<>();
		for (String matchFieldString : flowRuleDTO.oxm_fields().keySet()) {
			matchTypes.add(new MatchType(matchFieldString,
					flowRuleDTO.oxm_fields().get(matchFieldString)));
		}
		FlowMatch flowMatch = new FlowMatch(matchTypes);

		new DeleteFlowRuleEvent(datapathID,
				tableID,
				flowRuleDTO.priority(),
				flowMatch,
				this.switchOperations).execute();

		return ResponseEntity.ok().build();
	}

	@PostMapping("/links")
	private ResponseEntity createLink(@RequestBody LinkDTO linkDTO) {
		PortDTO src = linkDTO.src_port();
		PortDTO dst = linkDTO.dst_port();

		new CreateLinkEvent(src.datapathID(),
				src.port_no(),
				dst.datapathID(),
				dst.port_no(),
				this.switchOperations).execute();

		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/links")
	private ResponseEntity deleteLink(@RequestBody LinkDTO linkDTO) {
		PortDTO src = linkDTO.src_port();
		PortDTO dst = linkDTO.dst_port();

		new DeleteLinkEvent(src.datapathID(),
				src.port_no(),
				dst.datapathID(),
				dst.port_no(),
				this.switchOperations).execute();

		return ResponseEntity.ok().build();
	}

	@PostMapping("/hosts")
	private ResponseEntity createHost(@RequestBody HostDTO hostDTO) {
		new CreateHostEvent(hostDTO, this.switchOperations).execute();
		return ResponseEntity.ok().build();
	}

}
