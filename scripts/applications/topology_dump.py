from neo4j import GraphDatabase, Transaction, Session
from utils.db_helper import connect_to_database


def topology_dump(tx: Transaction):
    HOST_SWITCH_LINKS_QUERY = (
        "match (s:OpenFlowSwitch)-[:ConnectedToHost]->(h) return s, h"
    )
    SWITCH_LINKS_QUERY = (
        "match (s:OpenFlowSwitch)-[:ConnectedToSwitch]->(s1) return s, s1"
    )
    host_switch_links = tx.run(HOST_SWITCH_LINKS_QUERY).fetch(1000)
    switch_links = tx.run(SWITCH_LINKS_QUERY).fetch(1000)
    for record in host_switch_links:
        print(
            f"Switch DPID: {record["s"]["datapathID"]} --- Host MAC: {record["h"]["nodeID"]}"
        )
    for record in switch_links:
        print(
            f"Switch DPID: {record["s"]["datapathID"]} --- Switch DPID: {record["s1"]["datapathID"]}"
        )

    print(f"Number of links: {len(host_switch_links) + len(switch_links)}")


if __name__ == "__main__":
    connect_to_database().execute_write(topology_dump)
