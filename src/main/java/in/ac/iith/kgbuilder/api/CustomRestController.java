package in.ac.iith.kgbuilder.api;

import java.util.List;
import java.util.ArrayList;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.nodes.OpenFlowSwitch;
import in.ac.iith.kgbuilder.database.repositories.OpenFlowSwitchRepository;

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
		this.switchRepository.save(openFlowSwitch);
		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{datapathID}")
	private ResponseEntity deleteSwitch(@PathVariable Long datapathID) {
		this.switchRepository.deleteById(datapathID);
		return ResponseEntity.ok().build();
	}

	@GetMapping("/{datapathID}/flowrules/{tableID}")
	private ResponseEntity<List<FlowRule>> getFlowRules(@PathVariable Long datapathID, @PathVariable Long tableID) {
		return ResponseEntity.ok(new ArrayList<>());
	}
}
