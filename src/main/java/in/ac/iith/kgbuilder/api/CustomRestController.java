package in.ac.iith.kgbuilder.api;

import java.util.HashSet;
import java.util.ListIterator;
import java.util.ArrayList;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.beans.factory.annotation.Autowired;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.nodes.MatchType;
import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowAction;
import in.ac.iith.kgbuilder.database.schema.nodes.OpenFlowSwitch;
import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.api.dto.flowrule.OFPAction;

@RestController
@RequestMapping("/ryu/openflow13")
public class CustomRestController {

	@Autowired
	private OpenFlowSwitchRepository switchOperations;

	@GetMapping("/{datapathID}")
	private ResponseEntity getSwitch(@PathVariable Long datapathID) {
		if (!this.switchOperations.existsById(datapathID)) {
			return ResponseEntity.notFound().build();
		}
		return ResponseEntity.ok().build();
	}

	@PostMapping("/{datapathID}")
	private ResponseEntity createSwitch(@PathVariable Long datapathID) {
		if (this.switchOperations.existsById(datapathID)) {
			return ResponseEntity.badRequest().build();
		}
		OpenFlowSwitch openFlowSwitch = new OpenFlowSwitch(datapathID);
		openFlowSwitch = this.switchOperations.save(openFlowSwitch);
		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{datapathID}")
	private ResponseEntity deleteSwitch(@PathVariable Long datapathID) {
		this.switchOperations.deleteById(datapathID);
		return ResponseEntity.ok().build();
	}

	@PostMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity createFlowRule(@PathVariable Long datapathID, @PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {

		Optional<OpenFlowSwitch> switchQueryResult = this.switchOperations.findById(datapathID);
		if (switchQueryResult.isEmpty()) {
			return ResponseEntity.badRequest().build();
		}
		OpenFlowSwitch openFlowSwitch = switchQueryResult.get();

		HashSet<MatchType> matchTypes = new HashSet<>();
		for (String matchFieldString : flowRuleDTO.oxm_fields().keySet()) {
			matchTypes.add(new MatchType(matchFieldString,
					flowRuleDTO.oxm_fields().get(matchFieldString)));
		}

		ArrayList<HasActionType> hasActionType = new ArrayList<>();
		ListIterator<OFPAction> iterator = flowRuleDTO.ofpInstructions().getFirst()
				.ofpInstructionActions()
				.ofpAction().listIterator();
		while (iterator.hasNext()) {
			int order = iterator.nextIndex();
			ActionType actionType = new ActionType("OUTPUT",
					String.valueOf(iterator.next().ofpActionOutput().port()));
			hasActionType.add(new HasActionType(order, actionType));
		}
		FlowMatch flowMatch = new FlowMatch(matchTypes);
		FlowAction flowAction = new FlowAction(hasActionType);
		FlowRule flowRule = new FlowRule(flowMatch, flowAction);

		if (!openFlowSwitch.hasFlowRule(tableID, flowRuleDTO.priority(), flowRule)) {
			openFlowSwitch.addFlowRule(tableID, flowRuleDTO.priority(), flowRule);
			this.switchOperations.save(openFlowSwitch);
		}

		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity deleteFlowRule(@PathVariable Long datapathID, @PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {

		Optional<OpenFlowSwitch> switchQueryResult = this.switchOperations.findById(datapathID);
		if (switchQueryResult.isEmpty()) {
			return ResponseEntity.badRequest().build();
		}
		OpenFlowSwitch openFlowSwitch = switchQueryResult.get();

		HashSet<MatchType> matchTypes = new HashSet<>();
		for (String matchFieldString : flowRuleDTO.oxm_fields().keySet()) {
			matchTypes.add(new MatchType(matchFieldString,
					flowRuleDTO.oxm_fields().get(matchFieldString)));
		}
		FlowMatch flowMatch = new FlowMatch(matchTypes);

		Optional<FlowRule> hasFlowRule = openFlowSwitch.hasFlowMatch(tableID,
				flowRuleDTO.priority(),
				flowMatch);

		if (hasFlowRule.isPresent()) {
			this.switchOperations.deleteFlowRule(openFlowSwitch, flowRuleDTO.priority(), tableID,
					flowMatch);
		}

		return ResponseEntity.ok().build();
	}
}
