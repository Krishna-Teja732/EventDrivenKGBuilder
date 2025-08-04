package in.ac.iith.kgbuilder.database.repositories;

import org.springframework.data.neo4j.repository.Neo4jRepository;

import in.ac.iith.kgbuilder.database.schema.nodes.OpenFlowSwitch;

public interface OpenFlowSwitchRepository extends Neo4jRepository<OpenFlowSwitch, Long> {
}
