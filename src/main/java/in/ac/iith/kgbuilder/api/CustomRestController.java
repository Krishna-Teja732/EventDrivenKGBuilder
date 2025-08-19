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
		if (this.switchOperations.existsById(datapathID)) {
			return ResponseEntity.badRequest().build();
		}
		this.switchOperations.createSwitch(datapathID);
		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{datapathID}")
	private ResponseEntity deleteSwitch(@PathVariable Long datapathID) {
		this.switchOperations.deleteSwitch(datapathID);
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

		if (!this.switchOperations.flowRuleExists(flowRule.getNodeID())) {

			if (!this.switchOperations.flowMatchExists(flowMatch.getNodeID())) {
				this.switchOperations.createFlowMatch(flowMatch.getNodeID());

				for (MatchType matchType : flowMatch.getMatchTypes()) {
					this.switchOperations.createMatchType(matchType.getMatchField(),
							matchType.getMatchValue(), matchType.getNodeID(),
							flowMatch.getNodeID());
				}
			}

			if (!this.switchOperations.flowActionExists(flowAction.getNodeID())) {
				this.switchOperations.createFlowAction(flowAction.getNodeID());

				for (HasActionType hasActionType : flowAction.getHasActionTypes()) {
					ActionType actionType = hasActionType.getActionType();
					int order = hasActionType.getOrder();
					this.switchOperations.createActionType(actionType.getActionType(),
							actionType.getActionAttribute(),
							actionType.getNodeID(), order, flowAction.getNodeID());
				}
			}

			this.switchOperations.createFlowRule(flowRule.getNodeID(),
					flowMatch.getNodeID(),
					flowAction.getNodeID());
		}

		this.switchOperations.addFlowRuleToSwitch(datapathID, flowRuleDTO.priority(), tableID,
				flowRule.getNodeID());

		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity deleteFlowRule(@PathVariable Long datapathID, @PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {

		if (!this.switchOperations.existsById(datapathID)) {
			return ResponseEntity.badRequest().build();
		}

		HashSet<MatchType> matchTypes = new HashSet<>();
		for (String matchFieldString : flowRuleDTO.oxm_fields().keySet()) {
			matchTypes.add(new MatchType(matchFieldString,
					flowRuleDTO.oxm_fields().get(matchFieldString)));
		}
		FlowMatch flowMatch = new FlowMatch(matchTypes);

		this.switchOperations.deleteFlowRuleFromSwitch(datapathID,
				flowRuleDTO.priority(),
				tableID,
				flowMatch.getNodeID());

		return ResponseEntity.ok().build();
	}

	@PostMapping("/links")
	private ResponseEntity addLink(@RequestBody LinkDTO linkDTO) {
		PortDTO src = linkDTO.src_port();
		PortDTO dst = linkDTO.dst_port();

		this.switchOperations.createLink(src.datapathID(), src.port_no(), dst.datapathID(), dst.port_no());
		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/links")
	private ResponseEntity deleteLink(@RequestBody LinkDTO linkDTO) {
		PortDTO src = linkDTO.src_port();
		PortDTO dst = linkDTO.dst_port();

		this.switchOperations.deleteLink(src.datapathID(), src.port_no(), dst.datapathID(), dst.port_no());
		return ResponseEntity.ok().build();
	}

	@PostMapping("/hosts")
	private ResponseEntity addHost(@RequestBody HostDTO hostDTO) {
		this.switchOperations.createHost(hostDTO.mac_address(), hostDTO.port().datapathID(),
				hostDTO.port().port_no());
		return ResponseEntity.ok().build();
	}

}
