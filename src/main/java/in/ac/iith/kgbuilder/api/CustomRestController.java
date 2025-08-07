package in.ac.iith.kgbuilder.api;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.ArrayList;
import java.util.HashMap;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowTable;
import in.ac.iith.kgbuilder.database.schema.nodes.OpenFlowSwitch;
import in.ac.iith.kgbuilder.database.repositories.OpenFlowSwitchRepository;
import in.ac.iith.kgbuilder.api.dto.FlowRuleDTO;

@RestController
@RequestMapping("/ryu/openflow13")
public class CustomRestController {
	private final OpenFlowSwitchRepository switchRepository;

	public CustomRestController(OpenFlowSwitchRepository switchRepository) {
		this.switchRepository = switchRepository;
	}

	@PostMapping("/{datapathID}")
	private ResponseEntity createSwitch(@PathVariable Long datapathID) {
		OpenFlowSwitch openFlowSwitch = new OpenFlowSwitch(datapathID);
		openFlowSwitch = this.switchRepository.save(openFlowSwitch);
		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{datapathID}")
	private ResponseEntity deleteSwitch(@PathVariable Long datapathID) {
		this.switchRepository.deleteById(datapathID);
		return ResponseEntity.ok().build();
	}

	@PostMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity createFlowRule(@PathVariable Long datapathID, @PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		try {
			OpenFlowSwitch openFlowSwitch = this.switchRepository.findById(datapathID).get();
			FlowTable flowTable = new FlowTable(tableID, datapathID);
		} catch (NoSuchElementException exception) {
			return ResponseEntity.badRequest()
					.body(String.format("Switch with dpid %ld does not exist", datapathID));
		}
		return ResponseEntity.ok().build();
	}
}
