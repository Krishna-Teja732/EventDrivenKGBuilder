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

	private int order;

	@TargetNode
	private ActionType actionType;

	public HasActionType(int order, ActionType actionType) {
		// this.id = (long) Objects.hashCode(actionType.getNodeID() + ":" + order);
		this.actionType = actionType;
		this.order = order;
	}

	public int getOrder() {
		return order;
	}

	public ActionType getActionType() {
		return actionType;
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof HasActionType)) {
			return false;
		}
		return ((HasActionType) obj).id.equals(this.id);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.id);
	}

	@Override
	public String toString() {
		return String.format("HasActionType[order: %d, %s]", order, actionType);
	}
}
