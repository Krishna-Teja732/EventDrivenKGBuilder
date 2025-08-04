package in.ac.iith.kgbuilder.database.schema.nodes;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;

@Node
public class FlowAction {

	@Id
	private String graphID;
}
