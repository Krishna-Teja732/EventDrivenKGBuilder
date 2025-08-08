package in.ac.iith.kgbuilder.api.dto.flowrule;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OFPInstructionActions(
		@JsonProperty("actions") List<OFPAction> ofpAction,
		@JsonProperty("type") int type) {
}
