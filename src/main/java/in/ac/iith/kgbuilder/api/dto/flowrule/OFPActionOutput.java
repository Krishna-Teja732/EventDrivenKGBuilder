package in.ac.iith.kgbuilder.api.dto.flowrule;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OFPActionOutput(
		@JsonProperty("port") int port,
		@JsonProperty("type") int type) {
}
