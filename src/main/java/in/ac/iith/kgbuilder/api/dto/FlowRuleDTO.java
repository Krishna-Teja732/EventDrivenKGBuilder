package in.ac.iith.kgbuilder.api.dto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

public record FlowRuleDTO(
		@JsonProperty("priority") Long priority,
		@JsonProperty("oxm_fields") HashMap<String, String> oxm_fields,
		@JsonProperty("instructions") List<OFPInstructions> ofpInstructions) {
}

record OFPInstructions(
		@JsonProperty("OFPInstructionActions") OFPInstructionActions ofpInstructionActions) {
}

record OFPInstructionActions(
		@JsonProperty("actions") List<OFPAction> actionOutputs,
		@JsonProperty("type") int type) {

}

record OFPAction(
		@JsonProperty("OFPActionOutput") OFPActionOutput ofpActionOutput) {
}

record OFPActionOutput(
		@JsonProperty("port") int port,
		@JsonProperty("type") int type) {
}
