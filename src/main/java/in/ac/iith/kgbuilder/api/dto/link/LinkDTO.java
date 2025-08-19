package in.ac.iith.kgbuilder.api.dto.link;

import com.fasterxml.jackson.annotation.JsonProperty;

public record LinkDTO(
		@JsonProperty("src") PortDTO src_port,
		@JsonProperty("dst") PortDTO dst_port) {
}
