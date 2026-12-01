TOPOLOGY = [
    "ktree10",
    "ktree12",
]

FLOW_TUPLE = {
    "ecmpv1": "(eth_dst)",
    "ecmpv2": "(in_port eth_dst)",
    "ecmpv3": "(eth_src eth_dst)",
}


METRICS = [
    "ExecutionTime(s)",
    "QueuingDelay(s)",
    "TotalTime(s)",
]


APPROACH = {"id_with_skip": "HashKG", "id": "HashKG*", "no_id": "Baseline"}
