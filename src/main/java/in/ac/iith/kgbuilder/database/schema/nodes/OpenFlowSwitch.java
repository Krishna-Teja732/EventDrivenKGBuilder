package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.Set;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;

@Node
public class OpenFlowSwitch {

	@Id
	private Long datapathID;

	// For custom relations refer here:
	// https://community.neo4j.com/t/spring-data-neo4j-implement-relationship-entity-with-relationshipproperties-and-targetnode/38429/2?u=gerrit.meier
	// For Ordered Relations refer here:
	// https://neo4j.com/docs/ogm-manual/current/reference/#_ordering
	@Relationship(type = "HAS_FLOW_TABLE", direction = Direction.OUTGOING)
	private Set<FlowTable> flowTables;

	// TODO: implement equals() and hashcode() methods

	public OpenFlowSwitch(Long datapathID) {
		this.datapathID = datapathID;
	}

}
