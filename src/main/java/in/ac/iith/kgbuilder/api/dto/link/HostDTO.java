package in.ac.iith.kgbuilder.api.dto.link;

import com.fasterxml.jackson.annotation.JsonProperty;

public record HostDTO(
		@JsonProperty("mac") String mac_address,
		@JsonProperty("port") PortDTO port) {
}
