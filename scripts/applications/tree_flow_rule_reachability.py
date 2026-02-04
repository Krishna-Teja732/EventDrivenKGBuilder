from neo4j import GraphDatabase, Transaction, Session
from utils.db_helper import connect_to_database
from pprint import pprint


def tree_flow_rule_reachability(tx: Transaction):
    get_host_pairs = """
        match (src:Host)
        match (dest:Host) where src <> dest
        match (src)-[link:ConnectedToSwitch]->(s)
        return src, dest, s, link.dst_port as port
    """

    res = tx.run(get_host_pairs).fetch(1000000)

    # Each entry is a tuple (host_src_mac, host_dest_mac, src_access_switch_dpid, src_access_switch_port)
    host_pairs: list[tuple[str, str, int, int]] = list()
    for record in res:
        value = (
            record["src"]._properties["nodeID"],
            record["dest"]._properties["nodeID"],
            record["s"]._properties["nodeID"],
            record["port"],
        )
        if not value[0].startswith("00:00:00:00") or not value[1].startswith(
            "00:00:00:00"
        ):
            continue
        host_pairs.append(value)

    unreachable_host_pairs = 0
    iter = 0
    for src_host, dest_host, access_switch_dpid, access_switch_port in host_pairs:
        iter = iter + 1
        print(f"\rProgress: {(iter/len(host_pairs))*100:0.5f}%", end="")
        if not flow_rule_reachability_helper(
            tx, access_switch_dpid, access_switch_port, src_host, dest_host
        ):
            print(
                f"\rSrc Host: {src_host}, cannot reach {dest_host}, via {access_switch_dpid}"
            )
            unreachable_host_pairs += 1
    print("\nTotal number of host pairs: ", len(host_pairs))
    print("Number of host pairs that are not reachable: ", unreachable_host_pairs)
    print(
        "Number of host pairs that are reachable: ",
        len(host_pairs) - unreachable_host_pairs,
    )


def flow_rule_reachability_helper(
    tx: Transaction,
    access_switch_dpid: int,
    access_switch_port: int,
    src_host: str,
    dest_host: str,
    limit=10,
):
    test_host = None
    path: list[dict] = []

    iter = 0
    while test_host is None and access_switch_dpid is not None and iter < limit:
        iter += 1
        path.append(
            {
                "switch_dpid(hex)": hex(access_switch_dpid),
                "switch_dpid(decimal)": access_switch_dpid,
                "in_port": access_switch_port,
            }
        )
        # get_next_switch = """
        #     match (fe)-[:HasMatch]->(m)
        #     match (m)-[:HasMatchType]->(:MatchType {matchField: 'eth_dst', matchValue: $dest_mac})
        #     match (m)-[:HasMatchType]->(:MatchType {matchField: 'eth_src', matchValue: $src_mac})
        #     match (fe)-[:HasAction]->()-[:HasActionType]->(out:ActionType {actionType: 'OUTPUT'})
        #     match (s:ForwardingDevice {nodeID: $dpid})-[:HasFlowRule]->(fe)
        #     optional match (s)-[slink:ConnectedToSwitch {src_port: toInteger(out.actionAttribute)}]->(s1)
        #     optional match (s)-[:ConnectedToHost {src_port: toInteger(out.actionAttribute)}]->(h2:Host {nodeID: $dest_mac})
        #     return s1, h2, fe.nodeID as flow_rule_id, slink.dst_port as access_switch_port
        # """
        get_next_switch = """
            match (fe)-[:HasMatch]->(m)
            match (m)-[:HasMatchType]->(:MatchType {matchField: 'eth_dst', matchValue: $dest_mac})
            match (m)-[:HasMatchType]->(:MatchType {matchField: 'in_port', matchValue: toString($access_switch_port)})
            match (fe)-[:HasAction]->()-[:HasActionType]->(out:ActionType {actionType: 'OUTPUT'})
            match (s:ForwardingDevice {nodeID: toInteger($dpid)})-[:HasFlowRule]->(fe)
            optional match (s)-[slink:ConnectedToSwitch {src_port: toInteger(out.actionAttribute)}]->(s1)
            optional match (s)-[:ConnectedToHost {src_port: toInteger(out.actionAttribute)}]->(h2:Host {nodeID: $dest_mac})
            return s1, h2, fe.nodeID as flow_rule_id, slink.dst_port as access_switch_port
        """
        # get_next_switch = """
        #     match (fe)-[:HasMatch]->(m)
        #     match (m)-[:HasMatchType]->(:MatchType {matchField: 'eth_dst', matchValue: $dest_mac})
        #     match (fe)-[:HasAction]->()-[:HasActionType]->(out:ActionType {actionType: 'OUTPUT'})
        #     match (s:ForwardingDevice {nodeID: $dpid})-[:HasFlowRule]->(fe)
        #     optional match (s)-[slink:ConnectedToSwitch {src_port: toInteger(out.actionAttribute)}]->(s1)
        #     optional match (s)-[:ConnectedToHost {src_port: toInteger(out.actionAttribute)}]->(h2:Host {nodeID: $dest_mac})
        #     return s1, h2, fe.nodeID as flow_rule_id, slink.dst_port as access_switch_port
        # """
        res = tx.run(
            get_next_switch,
            dpid=access_switch_dpid,
            dest_mac=dest_host,
            src_mac=src_host,
            access_switch_port=access_switch_port,
        ).fetch(1)

        if len(res) == 0:
            break

        path[-1]["flow_rule_id"] = res[0]["flow_rule_id"]
        if res[0]["s1"] is not None:
            access_switch_dpid = res[0]["s1"]._properties["nodeID"]
        if res[0]["h2"] is not None:
            test_host = res[0]["h2"]._properties["nodeID"]
        access_switch_port = res[0]["access_switch_port"]

    if test_host == None:
        with open("flow_rule_rechability.log", "a") as file:
            out_dict = {"src": src_host, "dst": dest_host, "path": path}
            pprint(out_dict, stream=file)

    return test_host != None


if __name__ == "__main__":
    connect_to_database().execute_write(tree_flow_rule_reachability)
