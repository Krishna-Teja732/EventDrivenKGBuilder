package in.ac.iith.kgbuilder.api.dto.flowrule;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OFPInstructions(
		@JsonProperty("OFPInstructionActions") OFPInstructionActions ofpInstructionActions) {
}
