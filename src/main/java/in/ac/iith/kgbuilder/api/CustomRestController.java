package in.ac.iith.kgbuilder.api;

import java.util.HashSet;
import java.util.ListIterator;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Optional;
import java.util.NoSuchElementException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.neo4j.core.Neo4jOperations;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowTable;
import in.ac.iith.kgbuilder.database.schema.nodes.MatchType;
import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowAction;
import in.ac.iith.kgbuilder.database.schema.nodes.OpenFlowSwitch;
import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;
import in.ac.iith.kgbuilder.database.schema.relations.HasFlowRule;

import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.api.dto.flowrule.OFPInstructions;
import in.ac.iith.kgbuilder.api.dto.flowrule.OFPInstructionActions;
import in.ac.iith.kgbuilder.api.dto.flowrule.OFPAction;
import in.ac.iith.kgbuilder.api.dto.flowrule.OFPActionOutput;

@RestController
@RequestMapping("/ryu/openflow13")
public class CustomRestController {

	@Autowired
	private Neo4jOperations neo4jOperations;

	@GetMapping("/{datapathID}")
	private ResponseEntity getSwitch(@PathVariable Long datapathID) {
		if (!this.neo4jOperations.existsById(datapathID, OpenFlowSwitch.class)) {
			return ResponseEntity.notFound().build();
		}
		return ResponseEntity.ok().build();
	}

	@PostMapping("/{datapathID}")
	private ResponseEntity createSwitch(@PathVariable Long datapathID) {
		if (this.neo4jOperations.existsById(datapathID, OpenFlowSwitch.class)) {
			return ResponseEntity.badRequest().build();
		}
		OpenFlowSwitch openFlowSwitch = new OpenFlowSwitch(datapathID);
		openFlowSwitch = this.neo4jOperations.save(openFlowSwitch);
		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{datapathID}")
	private ResponseEntity deleteSwitch(@PathVariable Long datapathID) {
		this.neo4jOperations.deleteById(datapathID, OpenFlowSwitch.class);
		return ResponseEntity.ok().build();
	}

	@PostMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity createFlowRule(@PathVariable Long datapathID, @PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {

		Optional<OpenFlowSwitch> switchQueryResult = this.neo4jOperations.findById(datapathID,
				OpenFlowSwitch.class);
		if (switchQueryResult.isEmpty()) {
			return ResponseEntity.badRequest().build();
		}
		OpenFlowSwitch openFlowSwitch = switchQueryResult.get();

		HashSet<MatchType> matchTypes = new HashSet<>();
		for (String matchFieldString : flowRuleDTO.oxm_fields().keySet()) {
			matchTypes.add(new MatchType(matchFieldString,
					flowRuleDTO.oxm_fields().get(matchFieldString)));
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

		FlowTable flowTable = new FlowTable(tableID, datapathID);
		openFlowSwitch.addFlowTable(flowTable);
		FlowMatch flowMatch = new FlowMatch(matchTypes);
		FlowAction flowAction = new FlowAction(hasActionTypes);
		FlowRule flowRule = new FlowRule(flowMatch, flowAction);
		flowTable.addFlowRule(flowRuleDTO.priority(), flowRule);

		this.neo4jOperations.save(openFlowSwitch);

		return ResponseEntity.ok().build();
	}
}
