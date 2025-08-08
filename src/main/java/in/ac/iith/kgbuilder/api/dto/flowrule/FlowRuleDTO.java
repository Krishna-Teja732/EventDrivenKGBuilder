package in.ac.iith.kgbuilder.api.dto.flowrule;

import java.util.HashMap;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record FlowRuleDTO(
		@JsonProperty("priority") int priority,
		@JsonProperty("oxm_fields") HashMap<String, String> oxm_fields,
		@JsonProperty("instructions") List<OFPInstructions> ofpInstructions) {
}
