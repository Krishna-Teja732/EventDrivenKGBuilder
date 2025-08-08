package in.ac.iith.kgbuilder.database.schema.relations;

import java.util.Objects;

import org.springframework.data.neo4j.core.schema.RelationshipId;
import org.springframework.data.neo4j.core.schema.RelationshipProperties;
import org.springframework.data.neo4j.core.schema.TargetNode;

import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;

@RelationshipProperties
public class HasActionType {

	@RelationshipId
	private Long id;

	private String relationID;

	private int order;

	@TargetNode
	private ActionType actionType;

	public HasActionType(int order, ActionType actionType) {
		this.relationID = actionType.getNodeID() + ":" + order;
		this.actionType = actionType;
		this.order = order;
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof HasActionType)) {
			return false;
		}
		return ((HasActionType) obj).relationID.equals(this.relationID);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.relationID);
	}

	@Override
	public String toString() {
		return String.format("HasActionType[order: %d, %s]", order, actionType);
	}
}
