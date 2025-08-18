package in.ac.iith.kgbuilder.api.dto.flowrule;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OFPActionOutput(
		@JsonProperty("port") long port,
		@JsonProperty("type") int type) {
}
