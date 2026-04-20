import json
import argparse
import numpy as np
from copy import deepcopy
from pprint import pprint


async def send_request(method: str, url: str, body: dict):
    match method:
        case "post":
            pass
        case "delete":
            pass


def read_file(mod: str) -> list[dict]:
    with open(f"./events/events_{mod}.txt", "r") as file:
        result = file.readlines()

    events = list()
    for val in result:
        sep_index1 = val.index(",")
        sep_index2 = val.find(",", sep_index1 + 1)
        record = {
            "method": val[:sep_index1],
            "url": val[sep_index1 + 1 : sep_index2],
            "body": dict(),
            "type": "TopologyEvent",
        }
        if sep_index2 != -1:
            record["body"] = json.loads(
                val[sep_index2 + 1 :].rstrip("\n").replace("'", '"')
            )

        if record["url"].endswith("flowrule"):
            record["type"] = "FlowRuleEvent"

        events.append(record)
    return events


def simulate_events(events: list[dict]) -> list[dict]:
    final_events: list[dict] = list()
    deleted_flows: list[dict] = list()
    added_flows: list[dict] = list()

    ev_ind = 0
    while ev_ind < len(events):
        if np.random.choice([True, False], p=[0.6, 0.4]):
            ev = events[ev_ind]
            ev["method"] = "post"
            final_events.append(ev)
            ev_ind += 1
            if ev["type"] == "FlowRuleEvent":
                added_flows.append(deepcopy(ev))
        elif np.random.choice([True, False], p=[0.5, 0.5]) and len(added_flows) > 0:
            rand_ind = np.random.randint(0, len(added_flows))
            ev = added_flows[rand_ind]
            ev["method"] = "delete"
            final_events.append(ev)
            deleted_flows.append(deepcopy(ev))
            del added_flows[rand_ind]
        elif len(deleted_flows) > 0:
            rand_ind = np.random.randint(0, len(deleted_flows))
            ev = deleted_flows[rand_ind]
            ev["method"] = "post"
            final_events.append(ev)
            added_flows.append(deepcopy(ev))
            del deleted_flows[rand_ind]

    for ev in deleted_flows:
        ev["method"] = "post"
        final_events.append(ev)

    return final_events


def write_events(output_file: str, events: list[dict]):
    with open(output_file, "w") as file:
        for ev in events:
            file.write(f"{ev["method"]},{ev["url"]}")
            if ev["body"] == {}:
                file.write("\n")
            else:
                file.write(f",{ev["body"]}\n")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(
        prog="Add delete flow rules events",
        description="Add delete flow rules events based on existing events",
    )

    parser.add_argument("requests_file")
    parser.add_argument("output_file")
    args = parser.parse_args()

    events_file = args.requests_file
    output_file = args.output_file

    init_events = read_file(events_file)
    final_events = simulate_events(init_events)

    write_events(output_file, final_events)
