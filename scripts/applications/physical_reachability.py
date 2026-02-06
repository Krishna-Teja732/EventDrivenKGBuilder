from neo4j import GraphDatabase, Transaction, Session
from utils.db_helper import connect_to_database


def physical_reachability(tx: Transaction):
    get_host_pairs = """
        match (src:Host)
        match (dest:Host) where src.nodeID <> dest.nodeID
        return src, dest
    """
    host_pairs = len(tx.run(get_host_pairs).fetch(100000))

    QUERY = """
        match (h1:Host)
        match (h2:Host) where h1.nodeID <> h2.nodeID
        match (dest_dpid:ForwardingDevice)-[r:ConnectedToHost]->(h2)
        match path = shortestpath((h1)-[:ConnectedToSwitch*]->(dest_dpid))
        return h1.nodeID as src, h2.nodeID as dest
    """
    reachable_host_pairs = len(tx.run(QUERY).fetch(100000))
    print("Total number of host pairs: ", host_pairs)
    print(
        "Number of host pairs that are not reachable: ",
        host_pairs - reachable_host_pairs,
    )
    print("Number of host pairs that are reachable: ", reachable_host_pairs)


if __name__ == "__main__":
    connect_to_database().execute_write(physical_reachability)
