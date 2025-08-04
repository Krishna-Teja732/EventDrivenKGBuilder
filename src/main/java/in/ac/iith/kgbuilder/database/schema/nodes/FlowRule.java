package in.ac.iith.kgbuilder.database.schema.nodes;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.IdGenerator;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;
import org.springframework.data.neo4j.core.schema.GeneratedValue;

@Node
public class FlowRule {

	// static private class FlowRuleIDGenerator implements IdGenerator<String> {
	//
	// @Override
	// public String generateId(String label, Object object) {
	// assert object instanceof FlowRule;
	// FlowRule rule = (FlowRule) object;
	// String ID = rule.flowMatch.getID() + rule.flowAction.getID();
	// return ID;
	// }
	// }

	@Id
	@GeneratedValue
	private String graphID;

	@Relationship(type = "HAS_MATCH", direction = Direction.OUTGOING)
	protected FlowMatch flowMatch;

	@Relationship(type = "HAS_ACTION", direction = Direction.OUTGOING)
	protected FlowAction flowAction;
}
