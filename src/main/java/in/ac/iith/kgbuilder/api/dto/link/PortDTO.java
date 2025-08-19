package in.ac.iith.kgbuilder.api.dto.link;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PortDTO(
		@JsonProperty("dpid") Long datapathID,
		@JsonProperty("port_no") Long port_no) {
}
