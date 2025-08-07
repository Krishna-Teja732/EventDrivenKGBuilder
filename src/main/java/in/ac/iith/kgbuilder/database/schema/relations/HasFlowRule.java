package in.ac.iith.kgbuilder.database.schema.relations;

import java.util.Objects;

import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.RelationshipId;
import org.springframework.data.neo4j.core.schema.RelationshipProperties;
import org.springframework.data.neo4j.core.schema.TargetNode;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;

@RelationshipProperties
public class HasFlowRule {

	@RelationshipId
	private String relationID;

	private int priority;

	@TargetNode
	private FlowRule flowRule;

	public HasFlowRule(int priority, FlowRule flowRule) {
		this.relationID = flowRule.getFlowMatch().getNodeID() + ":" + priority;
		this.priority = priority;
		this.flowRule = flowRule;
	}

	public FlowRule getFlowRule() {
		return flowRule;
	}

	public int getPriority() {
		return priority;
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof HasFlowRule)) {
			return false;
		}
		return ((HasFlowRule) obj).relationID.equals(this.relationID);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.relationID);
	}
}
